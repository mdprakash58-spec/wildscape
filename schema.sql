CREATE DATABASE IF NOT EXISTS wildscape
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE wildscape;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL,
    email VARCHAR(254) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(10) NOT NULL,
    user_role ENUM('ADMIN', 'USER') DEFAULT 'USER',
    UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS parks (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(1000) DEFAULT NULL,
    district VARCHAR(100) NOT NULL,
    image_url VARCHAR(600) DEFAULT NULL,
    name VARCHAR(150) NOT NULL,
    place VARCHAR(180) NOT NULL,
    UNIQUE KEY uk_parks_name_district (name, district)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    confirmation_code VARCHAR(36) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    district VARCHAR(100) NOT NULL,
    hotel_required BIT(1) NOT NULL,
    name VARCHAR(120) NOT NULL,
    selected_park VARCHAR(150) DEFAULT NULL,
    booking_status ENUM('COMPLETED', 'CONFIRMED', 'PENDING', 'REJECTED') NOT NULL,
    travel_date DATE NOT NULL,
    visitors INT NOT NULL,
    user_id BIGINT DEFAULT NULL,
    UNIQUE KEY uk_bookings_confirmation_code (confirmation_code),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hotels (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    address VARCHAR(220) NOT NULL,
    demo_listing BIT(1) NOT NULL,
    district VARCHAR(100) NOT NULL,
    image_url VARCHAR(600) DEFAULT NULL,
    name VARCHAR(150) NOT NULL,
    price_per_night DECIMAL(10, 2) NOT NULL,
    total_rooms INT NOT NULL,
    distance_km DECIMAL(6, 2) DEFAULT NULL,
    facilities VARCHAR(400) DEFAULT NULL,
    rating DECIMAL(3, 2) DEFAULT NULL,
    rating_verified BIT(1) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hotel_reservations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    check_in DATE NOT NULL,
    check_out DATE NOT NULL,
    created_at DATETIME(6) NOT NULL,
    rooms INT NOT NULL,
    booking_status ENUM('COMPLETED', 'CONFIRMED', 'PENDING', 'REJECTED') NOT NULL,
    hotel_id BIGINT NOT NULL,
    user_id BIGINT DEFAULT NULL,
    destination VARCHAR(180) DEFAULT NULL,
    payment_status ENUM('PENDING_VERIFICATION', 'REJECTED', 'UNPAID', 'VERIFIED') DEFAULT 'UNPAID',
    total_amount DECIMAL(10, 2) DEFAULT NULL,
    trip_booking_id BIGINT DEFAULT NULL,
    CONSTRAINT fk_reservations_hotel FOREIGN KEY (hotel_id) REFERENCES hotels (id),
    CONSTRAINT fk_reservations_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_reservations_trip_booking FOREIGN KEY (trip_booking_id) REFERENCES bookings (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS payments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    admin_notes VARCHAR(500) DEFAULT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    recipient_confirmed BIT(1) NOT NULL,
    status ENUM('PENDING_VERIFICATION', 'REJECTED', 'UNPAID', 'VERIFIED') NOT NULL,
    submitted_at DATETIME(6) NOT NULL,
    test_mode BIT(1) NOT NULL,
    upi_id VARCHAR(120) NOT NULL,
    utr_number VARCHAR(64) NOT NULL,
    verified_at DATETIME(6) DEFAULT NULL,
    verified_by VARCHAR(254) DEFAULT NULL,
    reservation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    CONSTRAINT fk_payments_reservation FOREIGN KEY (reservation_id) REFERENCES hotel_reservations (id),
    CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS favorites (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) DEFAULT NULL,
    park_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    UNIQUE KEY uk_favorites_user_park (user_id, park_id),
    CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_favorites_park FOREIGN KEY (park_id) REFERENCES parks (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS contact_messages (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    created_at DATETIME(6) NOT NULL,
    email VARCHAR(254) NOT NULL,
    message VARCHAR(3000) NOT NULL,
    name VARCHAR(120) NOT NULL,
    phone VARCHAR(10) NOT NULL,
    admin_reply VARCHAR(3000) DEFAULT NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    replied_at DATETIME(6) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
