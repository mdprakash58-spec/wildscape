package com.wildscape;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hotels")
public class HotelController {
    private final HotelRepository hotels;
    private final HotelReservationRepository reservations;
    private final BookingRepository bookings;

    public HotelController(HotelRepository hotels, HotelReservationRepository reservations, BookingRepository bookings) {
        this.hotels = hotels;
        this.reservations = reservations;
        this.bookings = bookings;
    }

    @GetMapping("/search")
    public List<ApiDtos.HotelView> search(
        @RequestParam String district,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate checkin,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate checkout,
        @RequestParam(defaultValue="1") int rooms,
        @RequestParam(defaultValue="1") int guests,
        @RequestParam(defaultValue="distance") String sort
    ) {
        validateDates(checkin, checkout);
        if (rooms < 1 || rooms > 10 || guests < 1 || guests > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room or guest count is outside the allowed range.");
        }
        List<ApiDtos.HotelView> results = hotels.findByDistrictIgnoreCaseOrderByName(district).stream().map(hotel -> {
            long reserved = reservations.reservedRooms(hotel.getId(), checkin, checkout);
            int available = Math.max(0, hotel.getTotalRooms() - (int) reserved);
            return new ApiDtos.HotelView(
                hotel.getId(), hotel.getName(), hotel.getDistrict(), hotel.getAddress(), available,
                hotel.getPricePerNight(), hotel.getImageUrl(), hotel.isDemoListing(),
                hotel.getDistanceKm(), hotel.getFacilities(), hotel.getRating(), hotel.isRatingVerified()
            );
        }).filter(hotel -> hotel.availableRooms() >= rooms).toList();

        Comparator<ApiDtos.HotelView> comparator = switch (sort == null ? "distance" : sort) {
            case "price_asc" -> Comparator.comparing(ApiDtos.HotelView::pricePerNight)
                .thenComparing(HotelController::distanceOrMax);
            case "price_desc" -> Comparator.comparing(ApiDtos.HotelView::pricePerNight).reversed()
                .thenComparing(HotelController::distanceOrMax);
            default -> Comparator.comparing(HotelController::distanceOrMax)
                .thenComparing(ApiDtos.HotelView::pricePerNight);
        };
        return results.stream().sorted(comparator).toList();
    }

    private static BigDecimal distanceOrMax(ApiDtos.HotelView view) {
        return view.distanceKm() != null ? view.distanceKm() : BigDecimal.valueOf(9999);
    }

    @PostMapping("/{hotelId}/reservations")
    @Transactional
    public Map<String, Object> reserve(@PathVariable Long hotelId, @Valid @RequestBody ApiDtos.HotelReservationRequest body,
                                       @AuthenticationPrincipal AppUser user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to book a hotel.");
        }
        validateDates(body.checkIn(), body.checkOut());
        Hotel hotel = hotels.findById(hotelId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Hotel not found."));
        long reserved = reservations.reservedRooms(hotelId, body.checkIn(), body.checkOut());
        int available = hotel.getTotalRooms() - (int) reserved;
        if (available < body.rooms()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The selected room count is no longer available.");
        }

        TripBooking linkedTrip = null;
        if (body.tripBookingId() != null) {
            linkedTrip = bookings.findById(body.tripBookingId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip plan not found."));
            if (linkedTrip.getUser() == null || !linkedTrip.getUser().getId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to that trip plan.");
            }
        }

        String destination = body.destination() != null && !body.destination().isBlank()
            ? body.destination().trim()
            : (linkedTrip != null && linkedTrip.getSelectedPark() != null && !linkedTrip.getSelectedPark().isBlank()
                ? linkedTrip.getSelectedPark() + ", " + linkedTrip.getDistrict()
                : hotel.getDistrict());

        long nights = Math.max(1, ChronoUnit.DAYS.between(body.checkIn(), body.checkOut()));
        BigDecimal totalAmount = hotel.getPricePerNight()
            .multiply(BigDecimal.valueOf(nights))
            .multiply(BigDecimal.valueOf(body.rooms()));

        HotelReservation reservation = reservations.save(new HotelReservation(
            hotel, user, linkedTrip, destination, body.checkIn(), body.checkOut(), body.rooms(), totalAmount
        ));

        return Map.of(
            "status", "success",
            "reservationId", reservation.getId(),
            "totalAmount", totalAmount,
            "nights", nights,
            "destination", destination,
            "message", "Hotel booking saved. Continue to payment."
        );
    }

    private static void validateDates(LocalDate checkin, LocalDate checkout) {
        if (checkin.isBefore(LocalDate.now()) || !checkout.isAfter(checkin)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose valid check-in and check-out dates.");
        }
    }
}
