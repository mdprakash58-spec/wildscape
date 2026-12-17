package com.wildscape;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingRepository bookings;
    public BookingController(BookingRepository bookings) { this.bookings = bookings; }

    @PostMapping
    public ApiDtos.BookingView create(@Valid @RequestBody ApiDtos.BookingRequest body,
                                      @AuthenticationPrincipal AppUser user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to save your trip plan.");
        }
        if (body.travelDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Travel date must be today or later.");
        }
        return ApiDtos.BookingView.from(bookings.save(new TripBooking(
            user, body.name().trim(), body.district().trim(),
            body.travelDate(), body.visitors(), body.hotelRequired(),
            body.selectedPark() != null ? body.selectedPark().trim() : null
        )));
    }

    @GetMapping("/confirmation/{code}")
    @Transactional(readOnly = true)
    public ApiDtos.BookingView confirmation(@PathVariable String code, @AuthenticationPrincipal AppUser user) {
        TripBooking booking = bookings.findByConfirmationCode(code)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking confirmation not found."));
        if (user == null || (booking.getUser() != null && !booking.getUser().getId().equals(user.getId()) && user.getRole() != Role.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this trip booking.");
        }
        return ApiDtos.BookingView.from(booking);
    }

    @GetMapping("/mine")
    public List<ApiDtos.BookingView> mine(@AuthenticationPrincipal AppUser user) {
        return bookings.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream().map(ApiDtos.BookingView::from).toList();
    }
}
