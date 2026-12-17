package com.wildscape;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/trip-plans")
public class TripPlanController {
    private final BookingRepository bookings;
    private final HotelReservationRepository reservations;

    public TripPlanController(BookingRepository bookings, HotelReservationRepository reservations) {
        this.bookings = bookings;
        this.reservations = reservations;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ApiDtos.TripPlansResponse myTripPlans(@AuthenticationPrincipal AppUser user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to view your trip plans.");
        }
        List<ApiDtos.BookingView> tripPlans = bookings.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
            .map(ApiDtos.BookingView::from)
            .toList();
        List<ApiDtos.HotelReservationView> hotelBookings = reservations.findByUser_IdOrderByIdDesc(user.getId()).stream()
            .map(ApiDtos.HotelReservationView::from)
            .toList();
        return new ApiDtos.TripPlansResponse(ApiDtos.UserView.from(user), tripPlans, hotelBookings);
    }
}
