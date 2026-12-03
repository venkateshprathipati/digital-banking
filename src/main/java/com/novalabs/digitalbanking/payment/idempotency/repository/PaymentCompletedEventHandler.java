package com.novalabs.digitalbanking.payment.idempotency.repository;

import com.novalabs.digitalbanking.payment.event.PaymentCompletedEvent;

public interface PaymentCompletedEventHandler {
    void handle(PaymentCompletedEvent event);
}
