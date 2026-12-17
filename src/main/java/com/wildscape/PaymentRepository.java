package com.wildscape;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findAllByOrderBySubmittedAtDesc();
    List<Payment> findByReservation_IdOrderBySubmittedAtDesc(Long reservationId);
    Optional<Payment> findFirstByReservation_IdOrderBySubmittedAtDesc(Long reservationId);
    boolean existsByUtrNumberIgnoreCaseAndStatusNot(String utrNumber, PaymentStatus status);
}
