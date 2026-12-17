package com.wildscape;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/parks")
public class ParkController {
    private final ParkRepository parks;
    public ParkController(ParkRepository parks) { this.parks = parks; }

    @GetMapping
    public List<ApiDtos.ParkView> list(@RequestParam(required=false) String district,
                                       @RequestParam(required=false) String category) {
        List<Park> found = district != null && !district.isBlank()
            ? parks.findByDistrictIgnoreCaseOrderByName(district)
            : category != null && !category.isBlank()
                ? parks.findByCategoryIgnoreCaseOrderByName(category)
                : parks.findAll();
        return found.stream().map(ApiDtos.ParkView::from).toList();
    }

    @GetMapping("/lookup")
    public ApiDtos.ParkView lookup(@RequestParam String district, @RequestParam String name) {
        return parks.findFirstByNameIgnoreCaseAndDistrictIgnoreCase(name, district)
            .map(ApiDtos.ParkView::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Park not found"));
    }

    @GetMapping("/{id}")
    public ApiDtos.ParkView get(@PathVariable Long id) {
        return parks.findById(id).map(ApiDtos.ParkView::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Park not found"));
    }
}
