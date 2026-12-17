package com.wildscape;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "favorites", uniqueConstraints = @UniqueConstraint(name = "uk_favorites_user_park", columnNames = {"user_id", "park_id"}))
public class Favorite {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "park_id", nullable = false)
    private Park park;
    private Instant createdAt = Instant.now();

    protected Favorite() {}
    public Favorite(AppUser user, Park park) { this.user = user; this.park = park; }
    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public Park getPark() { return park; }
}
