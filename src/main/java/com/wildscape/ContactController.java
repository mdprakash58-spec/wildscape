package com.wildscape;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/contact")
public class ContactController {
    private final ContactMessageRepository messages;
    public ContactController(ContactMessageRepository messages) { this.messages = messages; }

    @PostMapping
    public Map<String, String> submit(@Valid @RequestBody ApiDtos.ContactRequest body) {
        try {
            messages.save(new ContactMessage(body.name().trim(), body.email().trim().toLowerCase(), body.phone(), body.message().trim()));
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Your message could not be saved right now.");
        }
        return Map.of("status", "success", "message", "Your message has been sent. Thank you!");
    }
}
