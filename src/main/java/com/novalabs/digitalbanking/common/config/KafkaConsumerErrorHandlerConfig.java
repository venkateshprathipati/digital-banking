package com.novalabs.digitalbanking.common.config;

import com.novalabs.digitalbanking.common.util.CorrelationContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.kafka.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.RetryListener;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
@Slf4j
public class KafkaConsumerErrorHandlerConfig {

    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(
            KafkaTemplate<String, Object> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
         new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (consumerRecord, exception) -> new TopicPartition(
                        consumerRecord.topic() + ".DLT",
                        consumerRecord.partition()
                )
        );
        //Do not consider recovery successful when DLT publishing fails.
        recoverer.setFailIfSendResultIsError(true);
        return recoverer;
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            DeadLetterPublishingRecoverer recoverer
    ) {
        ExponentialBackOffWithMaxRetries backOffWithMaxRetries =
                new ExponentialBackOffWithMaxRetries(3);
        backOffWithMaxRetries.setInitialInterval(1000L);
        backOffWithMaxRetries.setMultiplier(2.0);
        backOffWithMaxRetries.setMaxInterval(5000L);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOffWithMaxRetries);
        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class
        );

        errorHandler.setRetryListeners(
                new RetryListener() {
                    @Override
                    public void failedDelivery(ConsumerRecord<?, ?> record, Exception ex, int deliveryAttempt) {
                        log.error("Kafka retry attempt: {}, topic: {}, partition: {}, offset: {}, correlationId: {}",
                                deliveryAttempt, record.topic(), record.partition(), record.offset(), CorrelationContext.getCorrelationId());
                    }

                    @Override
                    public void recovered(ConsumerRecord<?, ?> record, Exception ex) {
                        log.info("Kafka record recovered to DLT, Topic: {}, offset: {}, correlationId: {}",
                                record.topic(), record.offset(), CorrelationContext.getCorrelationId());
                    }
                }
        );
        return errorHandler;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<Object, Object> kafkaListenerContainerFactory(
            ConcurrentKafkaListenerContainerFactoryConfigurer configurer,
            ConsumerFactory<Object, Object> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler
    ) {
        ConcurrentKafkaListenerContainerFactory<Object, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        configurer.configure(factory, consumerFactory);

        factory.setCommonErrorHandler(kafkaErrorHandler);
        return factory;
    }
}
