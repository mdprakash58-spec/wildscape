package com.wildscape;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Configuration
public class DataInitializer {
    private static final Map<String, String> DISTRICT_HUBS = Map.of(
        "Hassan", "Sakleshpur, Hassan",
        "Mysuru", "Mysuru",
        "Kodagu", "Madikeri, Kodagu",
        "Chikkamagaluru", "Chikkamagaluru",
        "Uttara Kannada", "Dandeli, Uttara Kannada",
        "Shivamogga", "Shivamogga",
        "Dakshina Kannada", "Belthangady, Dakshina Kannada",
        "Belagavi", "Khanapur, Belagavi",
        "Bengaluru", "Bannerghatta Road, Bengaluru",
        "Chamarajanagar", "Bandipur Road, Chamarajanagar"
    );

    @Bean
    CommandLineRunner initializeData(ParkRepository parks, HotelRepository hotels,
                                     HotelReservationRepository hotelReservations,
                                     UserRepository users, @Value("${wildscape.admin.email:}") String adminEmail) {
        return args -> {
            if (parks.count() == 0) {
                parks.saveAll(List.of(
                    park("Bisle Reserve Forest", "Hassan", "Sakleshpur, Hassan", "Forest", "Bisle-ReserverForest.jpg"),
                    park("Manjarabad Fort", "Hassan", "Sakleshpur, Hassan", "Historical Place", "Manjarabad%20fort.jpg"),
                    park("Nagarahole National Park", "Mysuru", "Mysuru region", "National Park", "Nagarhole%20National%20Park%2C%20Karnataka.jpg"),
                    park("Karanji Lake Nature Park", "Mysuru", "Mysuru", "Nature Park", "Karanji%20Lake%2C%20Mysore%28Karnataka%29.jpg"),
                    park("Pushpagiri Wildlife Sanctuary", "Kodagu", "Kodagu", "Wildlife Sanctuary", "Pushpagiri%20WildlifeSanctuary-Coorg.jpg"),
                    park("Brahmagiri Wildlife Sanctuary", "Kodagu", "Kodagu", "Wildlife Sanctuary", "Brahmagiri%20wildlife%20sanctuary.jpg"),
                    park("Kudremukh National Park", "Chikkamagaluru", "Chikkamagaluru", "National Park", "Kudremukha%20National%20Park.jpg"),
                    park("Bhadra Wildlife Sanctuary", "Chikkamagaluru", "Chikkamagaluru region", "Wildlife Sanctuary", "Bhadra%20rainforest%20dk.JPG"),
                    park("Dandeli Wildlife Sanctuary", "Uttara Kannada", "Dandeli, Uttara Kannada", "Wildlife Sanctuary", "Nature%20of%20dandeli.jpg"),
                    park("Anshi National Park", "Uttara Kannada", "Uttara Kannada", "National Park", "Kali%20river%20habitat%20shot.jpg"),
                    park("Sharavathi Valley Wildlife Sanctuary", "Shivamogga", "Shivamogga", "Wildlife Sanctuary", "Sharavathi%20Valley.jpg"),
                    park("Shettihalli Wildlife Sanctuary", "Shivamogga", "Shivamogga", "Wildlife Sanctuary", "Shettihalli%204.jpg"),
                    park("Kudremukh National Park", "Dakshina Kannada", "Dakshina Kannada region", "National Park", "Kudremukha%20forest.jpg"),
                    park("Western Ghats Forest", "Dakshina Kannada", "Western Ghats, Karnataka", "Forest", "Forests%20of%20the%20Western%20Ghat.jpg"),
                    park("Bhimgad Wildlife Sanctuary", "Belagavi", "Belagavi", "Wildlife Sanctuary", "https://www.optfind.com/Tourism/ImageTesting/Bhimgad-Wildlife-Sanctuary-Belagavi-Karnataka-India-293-1200x1200.jpg"),
                    park("Chorla Ghat", "Belagavi", "Belagavi", "Nature Spot", "Chorla-Ghat-Sep-2020.jpg"),
                    park("Bannerghatta National Park", "Bengaluru", "Bengaluru", "National Park", "Bannerghatta%20Park%20Banner.jpg"),
                    park("Turahalli Forest", "Bengaluru", "Bengaluru", "Forest", "Turahalli%20Forest%2C%20Bangalore%20%282024%29%2001.jpg"),
                    park("Bandipur National Park", "Chamarajanagar", "Chamarajanagar", "National Park", "Bandipur%20National%20Park%2C%20Karnataka%2C%20Nature.jpg"),
                    park("BRT Tiger Reserve", "Chamarajanagar", "Chamarajanagar", "Wildlife Sanctuary", "BRT%20Tiger%20Reserve%20entrance%20Hondarabalu.jpg")
                ));
            }

            if (hotels.count() == 0) {
                hotels.saveAll(List.of(
                    demoHotel("WildScape Demo Stay - Hassan", "Hassan", "Sakleshpur, Hassan", 8, "1800.00", "4.2",
                        "Wi-Fi, Free Parking, Forest View, Breakfast Included (Demo)",
                        "https://images.unsplash.com/photo-1587061949409-02df41d5e562?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Mysuru", "Mysuru", "Mysuru", 12, "2200.00", "5.5",
                        "Wi-Fi, Parking, Guided Nature Walk, Dining (Demo)",
                        "https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Kodagu", "Kodagu", "Madikeri, Kodagu", 10, "2600.00", "3.8",
                        "Wi-Fi, Estate View, Campfire Access, Hot Water (Demo)",
                        "https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Chikkamagaluru", "Chikkamagaluru", "Chikkamagaluru", 7, "2400.00", "4.6",
                        "Wi-Fi, Hilltop Patio, Parking, Coffee Estate Trail (Demo)",
                        "https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Uttara Kannada", "Uttara Kannada", "Dandeli, Uttara Kannada", 8, "2100.00", "3.5",
                        "Wi-Fi, Riverfront Deck, Parking, Local Meals (Demo)",
                        "https://images.unsplash.com/photo-1571896349842-33c89424de2d?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Shivamogga", "Shivamogga", "Shivamogga", 6, "1900.00", "5.1",
                        "Wi-Fi, Parking, Balcony, 24h Front Desk (Demo)",
                        "https://images.unsplash.com/photo-1596394516093-501ba68a0ba6?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Dakshina Kannada", "Dakshina Kannada", "Belthangady, Dakshina Kannada", 9, "2300.00", "4.9",
                        "Wi-Fi, Forest Trail Access, Parking, Dining (Demo)",
                        "https://images.unsplash.com/photo-1582719508461-905c673771fd?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Belagavi", "Belagavi", "Khanapur, Belagavi", 7, "2000.00", "4.0",
                        "Wi-Fi, Parking, Garden Courtyard, Breakfast (Demo)",
                        "https://images.unsplash.com/photo-1564501049412-61c2a3083791?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Bengaluru", "Bengaluru", "Bannerghatta Road, Bengaluru", 15, "2000.00", "3.2",
                        "Wi-Fi, AC Rooms, Parking, Restaurant (Demo)",
                        "https://images.unsplash.com/photo-1551882547-ff40c63fe5fa?auto=format&fit=crop&w=800&q=80"),
                    demoHotel("WildScape Demo Stay - Chamarajanagar", "Chamarajanagar", "Bandipur Road, Chamarajanagar", 5, "1800.00", "2.9",
                        "Wi-Fi, Safari Pickup Desk, Parking, Eco Cottages (Demo)",
                        "https://images.unsplash.com/photo-1540541338287-41700207dee6?auto=format&fit=crop&w=800&q=80")
                ));
            }

            backfillExistingHotels(hotels);
            seedAdditionalDistrictDemoStays(hotels);
            backfillExistingReservations(hotelReservations);

            if (!adminEmail.isBlank()) {
                users.findByEmailIgnoreCase(adminEmail.trim()).ifPresent(user -> {
                    if (user.getRole() != Role.ADMIN) {
                        user.setRole(Role.ADMIN);
                        users.save(user);
                    }
                });
            }
        };
    }

    private static void backfillExistingHotels(HotelRepository hotels) {
        String[] fallbackImages = {
            "https://images.unsplash.com/photo-1587061949409-02df41d5e562?auto=format&fit=crop&w=800&q=80",
            "https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=800&q=80",
            "https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?auto=format&fit=crop&w=800&q=80",
            "https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?auto=format&fit=crop&w=800&q=80"
        };
        List<Hotel> all = hotels.findAll();
        int idx = 0;
        for (Hotel h : all) {
            boolean changed = false;
            if (h.getDistanceKm() == null) {
                h.setDistanceKm(BigDecimal.valueOf(3.5 + (idx % 5) * 1.4));
                changed = true;
            }
            if (h.getFacilities() == null || h.getFacilities().isBlank()) {
                h.setFacilities(h.isDemoListing()
                    ? "Wi-Fi, Free Parking, Forest View, Local Dining (Demo)"
                    : "Wi-Fi, Parking, 24h Front Desk");
                changed = true;
            }
            if (h.getImageUrl() == null || h.getImageUrl().isBlank()) {
                h.setImageUrl(fallbackImages[idx % fallbackImages.length]);
                changed = true;
            }
            if (changed) {
                hotels.save(h);
            }
            idx++;
        }
    }

    private static void seedAdditionalDistrictDemoStays(HotelRepository hotels) {
        for (Map.Entry<String, String> entry : DISTRICT_HUBS.entrySet()) {
            String district = entry.getKey();
            String hub = entry.getValue();
            List<Hotel> existing = hotels.findByDistrictIgnoreCaseOrderByName(district);
            if (existing.size() >= 3) continue;

            String ecoRetreatName = "Forest Canopy Eco Lodge (Demo) - " + district;
            if (existing.stream().noneMatch(h -> h.getName().equalsIgnoreCase(ecoRetreatName))) {
                hotels.save(demoHotel(ecoRetreatName, district, "Near Wildlife Gate, " + hub, 6, "2850.00", "2.4",
                    "Wi-Fi, Eco Cottages, Nature Trail, Breakfast, Campfire (Demo)",
                    "https://images.unsplash.com/photo-1510798831971-661eb04b3739?auto=format&fit=crop&w=800&q=80"));
            }

            String budgetStayName = "Wilderness Valley Inn (Demo) - " + district;
            if (existing.stream().noneMatch(h -> h.getName().equalsIgnoreCase(budgetStayName))) {
                hotels.save(demoHotel(budgetStayName, district, "Forest Approach Road, " + hub, 10, "1550.00", "9.6",
                    "Free Parking, Hot Water, Family Rooms, Tea/Coffee (Demo)",
                    "https://images.unsplash.com/photo-1445019980597-93fa8acb246c?auto=format&fit=crop&w=800&q=80"));
            }
        }
    }

    private static void backfillExistingReservations(HotelReservationRepository hotelReservations) {
        for (HotelReservation r : hotelReservations.findAll()) {
            boolean changed = false;
            if (r.getTotalAmount() == null && r.getHotel() != null) {
                long nights = Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(r.getCheckIn(), r.getCheckOut()));
                r.setTotalAmount(r.getHotel().getPricePerNight()
                    .multiply(BigDecimal.valueOf(nights))
                    .multiply(BigDecimal.valueOf(Math.max(1, r.getRooms()))));
                changed = true;
            }
            if (r.getDestination() == null && r.getHotel() != null) {
                r.setDestination(r.getHotel().getDistrict());
                changed = true;
            }
            if (changed) {
                hotelReservations.save(r);
            }
        }
    }

    private static Park park(String name, String district, String place, String category, String file) {
        String image = file.startsWith("http") ? file : "https://commons.wikimedia.org/wiki/Special:FilePath/" + file;
        return new Park(name, district, place, category, image, name + " is a nature destination in " + place + ", Karnataka.");
    }

    private static Hotel demoHotel(String name, String district, String address, int rooms, String price,
                                   String distanceKm, String facilities, String imageUrl) {
        return new Hotel(name, district, address, rooms, new BigDecimal(price), imageUrl, true,
            new BigDecimal(distanceKm), facilities, null, false);
    }
}
