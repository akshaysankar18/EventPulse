package com.eventpulse.service.impl;

import com.eventpulse.entity.Event;
import com.eventpulse.entity.Payment;
import com.eventpulse.entity.Registration;
import com.eventpulse.enums.CancellationSource;
import com.eventpulse.enums.PaymentStatus;
import com.eventpulse.enums.RefundStatus;
import com.eventpulse.enums.RegistrationStatus;
import com.eventpulse.repository.PaymentRepository;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Component
public class RefundTrackingHelper {

    private final PaymentRepository paymentRepository;

    public RefundTrackingHelper(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    /**
     * Evaluates and records refund tracking metadata when a registration transitions to CANCELLED.
     * Guards against duplicate refund initialization and never simulates payment/refund transactions.
     */
    public void applyCancellationAndRefundStatus(Registration registration,
                                                 Event event,
                                                 CancellationSource source,
                                                 String reasonNote,
                                                 Instant timestamp) {
        registration.setStatus(RegistrationStatus.CANCELLED);
        registration.setCancelledAt(timestamp);
        registration.setCancellationSource(source);

        // Prevent duplicate refund processing if already evaluated
        if (registration.getRefundStatus() != null && registration.getRefundStatus() != RefundStatus.NONE) {
            return;
        }

        if (!event.isPaid() || event.getRegistrationFee() == null || event.getRegistrationFee().compareTo(BigDecimal.ZERO) <= 0) {
            registration.setRefundStatus(RefundStatus.NOT_REQUIRED);
            registration.setRefundAmountPaise(0L);
            registration.setRefundReason("Free event — no payment collected.");
            registration.setRefundRequestedAt(timestamp);
            registration.setRefundUpdatedAt(timestamp);
            return;
        }

        Optional<Payment> capturedPayment = paymentRepository.findFirstByRegistrationIdAndStatusOrderByPaidAtDesc(
            registration.getId(), PaymentStatus.CAPTURED
        );
        if (capturedPayment.isPresent() && capturedPayment.get().getAmountPaise() > 0) {
            registration.setRefundStatus(RefundStatus.PENDING);
            registration.setRefundAmountPaise(capturedPayment.get().getAmountPaise());
            registration.setRefundReason(reasonNote);
            registration.setRefundRequestedAt(timestamp);
            registration.setRefundUpdatedAt(timestamp);
        } else {
            registration.setRefundStatus(RefundStatus.NOT_REQUIRED);
            registration.setRefundAmountPaise(0L);
            registration.setRefundReason("No captured payment record exists for this registration.");
            registration.setRefundRequestedAt(timestamp);
            registration.setRefundUpdatedAt(timestamp);
        }
    }
}
