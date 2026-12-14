package com.eventpulse.payment;

/**
 * Payment gateway abstraction isolating future Razorpay integration
 * from core event, registration, and cancellation workflows.
 */
public interface PaymentGateway {

    boolean isConfigured();

    String gatewayName();

    String createOrder(Long registrationId, long amountPaise, String currency);

    String initiateRefund(String gatewayPaymentId, long amountPaise, String reason);
}
