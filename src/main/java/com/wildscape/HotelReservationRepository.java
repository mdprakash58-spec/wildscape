package com.wildscape;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HotelReservationRepository extends JpaRepository<HotelReservation, Long> {
    List<HotelReservation> findAllByOrderByIdDesc();
    List<HotelReservation> findByUser_IdOrderByIdDesc(Long userId);
    Optional<HotelReservation> findByIdAndUser_Id(Long id, Long userId);

    @Query("select coalesce(sum(r.rooms), 0) from HotelReservation r " +
            "where r.hotel.id = :hotelId and r.status in (com.wildscape.BookingStatus.PENDING, com.wildscape.BookingStatus.CONFIRMED) " +
            "and r.checkIn < :checkOut and r.checkOut > :checkIn")
    Long reservedRooms(@Param("hotelId") Long hotelId, @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut);
}
