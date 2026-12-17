package com.wildscape;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findByUser_IdOrderByIdDesc(Long userId);
    Optional<Favorite> findByUser_IdAndPark_Id(Long userId, Long parkId);
}
