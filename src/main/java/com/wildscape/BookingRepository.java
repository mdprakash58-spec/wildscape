package com.wildscape;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<TripBooking, Long> {
    Optional<TripBooking> findByConfirmationCode(String code);
    List<TripBooking> findAllByOrderByCreatedAtDesc();
    List<TripBooking> findByUser_IdOrderByCreatedAtDesc(Long userId);
    long countByStatus(BookingStatus status);
}
