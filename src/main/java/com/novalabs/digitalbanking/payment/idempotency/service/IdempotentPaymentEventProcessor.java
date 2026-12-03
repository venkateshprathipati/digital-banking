package com.novalabs.digitalbanking.payment.idempotency.service;

import com.novalabs.digitalbanking.common.config.KafkaConfig;
import com.novalabs.digitalbanking.payment.event.PaymentCompletedEvent;
import com.novalabs.digitalbanking.payment.idempotency.repository.PaymentCompletedEventHandler;
import com.novalabs.digitalbanking.payment.idempotency.repository.ProcessedKafkaEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@Slf4j
public class IdempotentPaymentEventProcessor {

    public static final String CONSUMER_NAME = "payment-completed-processor";

    private final ProcessedKafkaEventRepository processedKafkaEventRepository;

    private final PaymentCompletedEventHandler paymentCompletedEventHandler;

    public IdempotentPaymentEventProcessor(
            ProcessedKafkaEventRepository processedKafkaEventRepository,
            PaymentCompletedEventHandler paymentCompletedEventHandler
    ) {
        this.processedKafkaEventRepository = processedKafkaEventRepository;
        this.paymentCompletedEventHandler = paymentCompletedEventHandler;
    }

    @Transactional
    public void process(PaymentCompletedEvent event) {
        Objects.requireNonNull(event, "Payment event cannot be null");

        String eventId = Objects.requireNonNull(
                event.paymentReference(),
                "Payment reference cannot be null"
        );

        boolean claimed = processedKafkaEventRepository.claimEvent(
                CONSUMER_NAME,
                eventId,
                KafkaConfig.PAYMENT_COMPLETED_TOPIC
        );

        if (!claimed) {
            log.info("Duplicate Kafka event skipped. consumer={}, eventId={}", CONSUMER_NAME, eventId);
            return;
        }

        paymentCompletedEventHandler.handle(event);
    }
}
