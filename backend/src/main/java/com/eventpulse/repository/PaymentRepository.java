package com.eventpulse.repository;

import com.eventpulse.entity.Payment;
import com.eventpulse.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findFirstByRegistrationIdAndStatusOrderByPaidAtDesc(Long registrationId, PaymentStatus status);
    void deleteByEventId(Long eventId);
}
