package com.wildscape;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ParkRepository extends JpaRepository<Park, Long> {
    List<Park> findByDistrictIgnoreCaseOrderByName(String district);
    List<Park> findByCategoryIgnoreCaseOrderByName(String category);
    Optional<Park> findFirstByNameIgnoreCaseAndDistrictIgnoreCase(String name, String district);
}
