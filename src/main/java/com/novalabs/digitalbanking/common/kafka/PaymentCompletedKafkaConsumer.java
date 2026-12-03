package com.novalabs.digitalbanking.common.kafka;

import com.novalabs.digitalbanking.common.config.KafkaConfig;
import com.novalabs.digitalbanking.payment.event.PaymentCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PaymentCompletedKafkaConsumer {

    @KafkaListener(
            topics = KafkaConfig.PAYMENT_COMPLETED_TOPIC
    )
    public void consume(PaymentCompletedEvent event){

        if ("11111111-1111-1111-1111-111111111111"
                .equals(event.paymentReference())) {

            throw new IllegalStateException(
                    "Simulated Kafka consumer failure for DLT testing"
            );
        }
        log.info(
                "Kafka payment.completed consumed. " +
                        "paymentReference={}, sourceAccountId={}, " +
                        "destinationAccountId={}, amount={}, currency={}",
                event.paymentReference(),
                event.sourceAccountId(),
                event.destinationAccountId(),
                event.amount(),
                event.currency()
        );
        System.out.println(
                "Received payment event: "
                        + event.paymentReference()
        );
    }
}
