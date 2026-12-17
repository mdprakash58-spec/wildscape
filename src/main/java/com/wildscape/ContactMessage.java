package com.wildscape;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "contact_messages")
public class ContactMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 254)
    private String email;
    @Column(nullable = false, length = 10)
    private String phone;
    @Column(nullable = false, length = 3000)
    private String message;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "is_read", nullable = false, columnDefinition = "BOOLEAN NOT NULL DEFAULT FALSE")
    private boolean read;
    @Column(name = "admin_reply", length = 3000)
    private String adminReply;
    @Column(name = "replied_at")
    private Instant repliedAt;

    protected ContactMessage() {}
    public ContactMessage(String name, String email, String phone, String message) {
        this.name = name; this.email = email; this.phone = phone; this.message = message;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isRead() { return read; }
    public String getAdminReply() { return adminReply; }
    public Instant getRepliedAt() { return repliedAt; }
    public void setRead(boolean read) { this.read = read; }
    public void setAdminReply(String adminReply) { this.adminReply = adminReply; this.repliedAt = Instant.now(); }
}
