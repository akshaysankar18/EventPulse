package com.eventpulse.payment;

import org.springframework.stereotype.Component;

/**
 * Default adapter used when no payment gateway (e.g. Razorpay) is configured.
 * Never simulates payments or refunds.
 */
@Component
public class UnconfiguredPaymentGateway implements PaymentGateway {

    @Override
    public boolean isConfigured() {
        return false;
    }

    @Override
    public String gatewayName() {
        return "NONE";
    }

    @Override
    public String createOrder(Long registrationId, long amountPaise, String currency) {
        throw new UnsupportedOperationException("No payment gateway is configured. Only free events are active.");
    }

    @Override
    public String initiateRefund(String gatewayPaymentId, long amountPaise, String reason) {
        throw new UnsupportedOperationException("No payment gateway is configured to process external refunds.");
    }
}
