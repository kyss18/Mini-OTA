package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.request.Tour.SaveHotspotsRequest;
import com.Mini_OTA.rebuild.domain.request.Tour.UpdateSceneRequest;
import com.Mini_OTA.rebuild.domain.response.Tour.TourResponse;
import com.Mini_OTA.rebuild.domain.response.Tour.TourResponse.HotspotDto;
import com.Mini_OTA.rebuild.domain.response.Tour.TourResponse.SceneDto;
import com.Mini_OTA.rebuild.service.TourService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tours")
public class TourController {
    private static final String CAN_EDIT = "hasAnyAuthority('HOTEL_UPDATE_OWN','HOTEL_UPDATE_ALL')";

    private final TourService tourService;

    public TourController(TourService tourService) {
        this.tourService = tourService;
    }

    @GetMapping("/hotels/{hotelId}")
    @ApiMessage("Get panorama tour of a hotel")
    public ResponseEntity<TourResponse> getTour(@PathVariable Long hotelId,
                                                @RequestParam(required = false) Long roomId) {
        return ResponseEntity.ok(tourService.getTour(hotelId, roomId));
    }

    @PostMapping("/hotels/{hotelId}/sync")
    @PreAuthorize(CAN_EDIT)
    @ApiMessage("Sync panorama scenes of a hotel and return its tour")
    public ResponseEntity<TourResponse> syncTour(@PathVariable Long hotelId) throws Exception {
        return ResponseEntity.ok(tourService.syncTour(hotelId));
    }

    @PutMapping("/scenes/{id}")
    @PreAuthorize(CAN_EDIT)
    @ApiMessage("Update a panorama's name / start flag")
    public ResponseEntity<SceneDto> updateScene(@PathVariable String id,
                                                @Valid @RequestBody UpdateSceneRequest req) throws Exception {
        return ResponseEntity.ok(tourService.updateScene(id, req));
    }

    @PutMapping("/scenes/{id}/hotspots")
    @PreAuthorize(CAN_EDIT)
    @ApiMessage("Replace the hotspots of a panorama")
    public ResponseEntity<List<HotspotDto>> saveHotspots(@PathVariable String id,
                                                         @Valid @RequestBody SaveHotspotsRequest req) throws Exception {
        return ResponseEntity.ok(tourService.saveHotspots(id, req));
    }
}
