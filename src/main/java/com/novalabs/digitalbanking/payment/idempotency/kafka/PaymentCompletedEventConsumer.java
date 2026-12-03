package com.novalabs.digitalbanking.payment.idempotency.kafka;

import com.novalabs.digitalbanking.payment.event.PaymentCompletedEvent;
import com.novalabs.digitalbanking.payment.idempotency.service.IdempotentPaymentEventProcessor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentCompletedEventConsumer {
    private final IdempotentPaymentEventProcessor processor;

    public PaymentCompletedEventConsumer(
            IdempotentPaymentEventProcessor processor
    ){
        this.processor = processor;
    }

    @KafkaListener(
            topics = "payment.completed",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(PaymentCompletedEvent event){
        processor.process(event);
    }
}
