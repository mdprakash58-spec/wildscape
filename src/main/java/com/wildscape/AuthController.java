package com.wildscape;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;

    public AuthController(UserRepository users, PasswordEncoder passwordEncoder,
                          @Value("${wildscape.admin.email:}") String adminEmail) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim().toLowerCase(Locale.ROOT);
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) { return Map.of("token", csrfToken.getToken()); }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody ApiDtos.RegisterRequest body) {
        String email = body.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiDtos.Message("error", "An account with this email already exists."));
        }
        Role role = !adminEmail.isBlank() && adminEmail.equals(email) ? Role.ADMIN : Role.USER;
        AppUser user = users.save(new AppUser(body.name().trim(), email, body.phone(), passwordEncoder.encode(body.password()), role));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "status", "success", "message", "Registration successful. You can now log in.", "user", ApiDtos.UserView.from(user)
        ));
    }

    @GetMapping("/me")
    public ApiDtos.UserView me(@AuthenticationPrincipal AppUser user) { return ApiDtos.UserView.from(user); }

}
