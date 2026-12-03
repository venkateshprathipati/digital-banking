package com.novalabs.digitalbanking.payment.idempotency.service;

import com.novalabs.digitalbanking.payment.event.PaymentCompletedEvent;
import com.novalabs.digitalbanking.payment.idempotency.repository.PaymentCompletedEventHandler;
import org.springframework.stereotype.Service;

@Service
public class PaymentCompletedEventHandlerImpl
        implements PaymentCompletedEventHandler {

    @Override
    public void handle(PaymentCompletedEvent event) {

        // Delegate to your EXISTING payment/transaction service.
        // Do not add duplicate debit/credit logic here.

        throw new UnsupportedOperationException(
                "Connect the existing payment processing service here"
        );
    }
}