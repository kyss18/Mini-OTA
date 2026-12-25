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

    @PostMapping("/create-states-and-cities")
    @ApiMessage("Create US states and cities")
    public ResponseEntity<LocationSeedDevService.SeedResult> createStatesAndCities() throws IOException {
        LocationSeedDevService.SeedResult result = this.locationSeedDevService.seed();
        this.locationService.evictAll();
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    public record SeedAllResult(LocationSeedDevService.VnSeedResult vietnam,
                                LocationSeedDevService.SeedResult us) {}

    @PostMapping("/seed-provinces-wards")
    @ApiMessage("Seed all provinces and wards")
    public ResponseEntity<SeedAllResult> seedProvincesAndWards() throws IOException {
        LocationSeedDevService.VnSeedResult vietnam = this.locationSeedDevService.seedVietnam();
        LocationSeedDevService.SeedResult us = this.locationSeedDevService.seed();
        this.locationService.evictAll();
        return ResponseEntity.status(HttpStatus.CREATED).body(new SeedAllResult(vietnam, us));
    }
}
