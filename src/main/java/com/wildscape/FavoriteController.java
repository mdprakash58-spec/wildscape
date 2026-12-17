package com.wildscape;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {
    private final FavoriteRepository favorites;
    private final ParkRepository parks;
    public FavoriteController(FavoriteRepository favorites, ParkRepository parks) { this.favorites = favorites; this.parks = parks; }

    @GetMapping
    public List<ApiDtos.ParkView> list(@AuthenticationPrincipal AppUser user) {
        return favorites.findByUser_IdOrderByIdDesc(user.getId()).stream().map(f -> ApiDtos.ParkView.from(f.getPark())).toList();
    }

    @PostMapping("/{parkId}")
    public ApiDtos.Message add(@AuthenticationPrincipal AppUser user, @PathVariable Long parkId) {
        Park park = parks.findById(parkId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Park not found"));
        if (favorites.findByUser_IdAndPark_Id(user.getId(), parkId).isEmpty()) favorites.save(new Favorite(user, park));
        return new ApiDtos.Message("success", "Park added to Favorites.");
    }

    @DeleteMapping("/{parkId}")
    public ApiDtos.Message remove(@AuthenticationPrincipal AppUser user, @PathVariable Long parkId) {
        favorites.findByUser_IdAndPark_Id(user.getId(), parkId).ifPresent(favorites::delete);
        return new ApiDtos.Message("success", "Park removed from Favorites.");
    }
}
