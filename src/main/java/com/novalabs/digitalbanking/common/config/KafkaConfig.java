package com.novalabs.digitalbanking.common.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String PAYMENT_COMPLETED_TOPIC =
            "payment.completed";

    public static final String PAYMENT_COMPLETED_DLT =
            "payment.completed.DLT";

    @Bean
    public NewTopic paymentCompletedTopic() {
        return TopicBuilder.name(PAYMENT_COMPLETED_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic paymentCompletedDltTopic(){
        return TopicBuilder.name(PAYMENT_COMPLETED_DLT)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
