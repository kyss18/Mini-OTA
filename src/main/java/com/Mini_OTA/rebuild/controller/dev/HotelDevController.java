package com.Mini_OTA.rebuild.controller.dev;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqUpdateHotelDTO;
import com.Mini_OTA.rebuild.search.dto.ReqSearchHotelDTO;
import com.Mini_OTA.rebuild.search.dto.ResSearchHotelDTO;
import com.Mini_OTA.rebuild.service.dev.HotelDevService;
import com.Mini_OTA.rebuild.service.dev.HotelSearchDevService;
import com.Mini_OTA.rebuild.service.dev.HotelSeedDevService;
import com.Mini_OTA.rebuild.service.dev.RoomTypeSeedDevService;

import jakarta.validation.Valid;
import java.io.IOException;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@Profile("dev")
@RequestMapping("/api/v1/dev")
public class HotelDevController {
    private final HotelDevService hotelDevService;
    private final HotelSearchDevService hotelSearchDevService;
    private final HotelSeedDevService hotelSeedDevService;
    private final RoomTypeSeedDevService roomTypeSeedDevService;

    public HotelDevController(HotelDevService hotelDevService, HotelSearchDevService hotelSearchDevService,
                              HotelSeedDevService hotelSeedDevService, RoomTypeSeedDevService roomTypeSeedDevService) {
        this.hotelDevService = hotelDevService;
        this.hotelSearchDevService = hotelSearchDevService;
        this.hotelSeedDevService = hotelSeedDevService;
        this.roomTypeSeedDevService = roomTypeSeedDevService;
    }

    @PostMapping("/hotels/seed")
    public ResponseEntity<HotelSeedDevService.SeedResult> seed() throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.hotelSeedDevService.seed());
    }

    @PostMapping("/room-types/seed")
    public ResponseEntity<RoomTypeSeedDevService.SeedResult> seedRoomTypes() {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomTypeSeedDevService.seed());
    }

    @DeleteMapping("/hotels/seed/vi")
    public ResponseEntity<HotelSeedDevService.DeleteResult> deleteVietnameseSeed() throws NotFound {
        return ResponseEntity.ok(this.hotelSeedDevService.deleteVietnamese());
    }

    @PostMapping("/hotels/search")
    public ResponseEntity<ResSearchHotelDTO> search(@Valid @RequestBody ReqSearchHotelDTO req) {
        return ResponseEntity.ok(this.hotelSearchDevService.search(req));
    }

    @PostMapping("/hotels/index/rebuild")
    public ResponseEntity<Map<String, Long>> rebuildIndex() {
        return ResponseEntity.ok(Map.of("indexedHotels", this.hotelDevService.rebuildIndex()));
    }

    @PostMapping("/hotels/reindex")
    public ResponseEntity<Long> reindex() {
        return ResponseEntity.ok(this.hotelDevService.reindexAll());
    }

    @PostMapping("/hotel")
    public ResponseEntity<Hotel> create(@RequestBody ReqCreateHotelDTO dto) throws ExceptMessage {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.hotelDevService.create(dto));
    }

    @PutMapping("/hotel")
    public ResponseEntity<Hotel> update(@RequestBody ReqUpdateHotelDTO dto) throws NotFound {
        return ResponseEntity.ok(this.hotelDevService.update(dto));
    }

    @DeleteMapping("/hotels/all")
    public ResponseEntity<HotelDevService.DeleteAllResult> deleteAll() {
        return ResponseEntity.ok(this.hotelDevService.deleteAll());
    }

    @DeleteMapping("/hotel/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) throws NotFound {
        this.hotelDevService.delete(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/hotels")
    public ResponseEntity<List<Hotel>> createAll(@RequestBody List<ReqCreateHotelDTO> dtos) throws ExceptMessage {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.hotelDevService.createAll(dtos));
    }
}
