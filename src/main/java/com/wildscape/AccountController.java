package com.wildscape;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/account")
public class AccountController {
    private final UserRepository users;
    private final BookingRepository bookings;
    private final FavoriteRepository favorites;
    private final PasswordEncoder passwordEncoder;

    public AccountController(UserRepository users, BookingRepository bookings, FavoriteRepository favorites,
                             PasswordEncoder passwordEncoder) {
        this.users = users;
        this.bookings = bookings;
        this.favorites = favorites;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/profile")
    public ApiDtos.ProfileView profile(@AuthenticationPrincipal AppUser user) {
        return profileFor(user);
    }

    @PutMapping("/profile")
    public ApiDtos.ProfileView update(@AuthenticationPrincipal AppUser user,
                                      @Valid @RequestBody ApiDtos.ProfileUpdateRequest body) {
        user.setFullName(body.name().trim());
        user.setPhone(body.phone().trim());
        return profileFor(users.save(user));
    }

    @PutMapping("/password")
    public ApiDtos.Message changePassword(@AuthenticationPrincipal AppUser user,
                                          @Valid @RequestBody ApiDtos.PasswordChangeRequest body) {
        if (!passwordEncoder.matches(body.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        if (!body.newPassword().equals(body.confirmNewPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New passwords do not match.");
        }
        user.setPasswordHash(passwordEncoder.encode(body.newPassword()));
        users.save(user);
        return new ApiDtos.Message("success", "Password updated successfully.");
    }

    ApiDtos.ProfileView profileFor(AppUser user) {
        return new ApiDtos.ProfileView(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
            user.getCreatedAt(), bookings.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
                .map(ApiDtos.BookingView::from).toList(), favorites.findByUser_IdOrderByIdDesc(user.getId()).stream()
                .map(favorite -> ApiDtos.ParkView.from(favorite.getPark())).toList());
    }
}
