package com.Mini_OTA.rebuild.controller.dev;

import com.Mini_OTA.rebuild.service.LocationService;
import com.Mini_OTA.rebuild.service.dev.LocationSeedDevService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

// Dev-only, public ("/api/v1/dev/**" is in SecurityConfig.PUBLIC_ENDPOINTS).
@RestController
@Profile("dev")
@RequestMapping("/api/v1/dev")
public class LocationDevController {
    private final LocationSeedDevService locationSeedDevService;
    private final LocationService locationService;

    public LocationDevController(LocationSeedDevService locationSeedDevService, LocationService locationService) {
        this.locationSeedDevService = locationSeedDevService;
        this.locationService = locationService;
    }

    // One click, no body: all US states + DC (province "US-XX") with their
    // major cities (ward "US-XX-NNN"). Calling again creates 0.
    @PostMapping("/create-states-and-cities")
    @ApiMessage("Create US states and cities")
    public ResponseEntity<LocationSeedDevService.SeedResult> createStatesAndCities() throws IOException {
        LocationSeedDevService.SeedResult result = this.locationSeedDevService.seed();
        // After the seed transaction committed: drop cached province/ward lists.
        this.locationService.evictAll();
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    public record SeedAllResult(LocationSeedDevService.VnSeedResult vietnam,
                                LocationSeedDevService.SeedResult us) {}

    // Re-seed every province/ward this project ships: Vietnam (real
    // administrative codes, seed/hotels-rooms.json) + US states/cities.
    // Only missing rows are inserted; nothing existing is changed or deleted.
    @PostMapping("/seed-provinces-wards")
    @ApiMessage("Seed all provinces and wards")
    public ResponseEntity<SeedAllResult> seedProvincesAndWards() throws IOException {
        LocationSeedDevService.VnSeedResult vietnam = this.locationSeedDevService.seedVietnam();
        LocationSeedDevService.SeedResult us = this.locationSeedDevService.seed();
        this.locationService.evictAll();
        return ResponseEntity.status(HttpStatus.CREATED).body(new SeedAllResult(vietnam, us));
    }
}
