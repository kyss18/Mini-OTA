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

// Dev-only, public, no validation: bulk-create hotels from a list of the
// same DTO used by POST /api/v1/hotels.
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

    // One click, no body: create the 100 real hotels (with rooms) from
    // seed/hotels-rooms.json plus the Vietnamese-named hotels from
    // seed/hotels-vi.json, each owned by a fake owner (seed.owner{N} /
    // seed.vi.owner{N} @miniota.local, password 123456). Already-seeded hotels are skipped.
    @PostMapping("/hotels/seed")
    public ResponseEntity<HotelSeedDevService.SeedResult> seed() throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.hotelSeedDevService.seed());
    }

    // One click, no body: give every hotel that has NO room type the 3 sample
    // types Standard / Deluxe / Suite (price, capacity, policy, description,
    // thumbnail, 2 images, ROOM amenities). No physical rooms. averagePrice is
    // recalculated. Hotels that already have a room type are skipped -> 2nd call creates 0.
    @PostMapping("/room-types/seed")
    public ResponseEntity<RoomTypeSeedDevService.SeedResult> seedRoomTypes() {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomTypeSeedDevService.seed());
    }

    // Delete only the Vietnamese-named seed hotels (seed/hotels-vi.json, owners
    // seed.vi.owner{N}@miniota.local) with their rooms, media and owners.
    // The 100 hotels from hotels-rooms.json are kept. Calling again -> 0.
    @DeleteMapping("/hotels/seed/vi")
    public ResponseEntity<HotelSeedDevService.DeleteResult> deleteVietnameseSeed() throws NotFound {
        return ResponseEntity.ok(this.hotelSeedDevService.deleteVietnamese());
    }

    // Search hotels in Elasticsearch. Everything (paging included) comes from the JSON
    // body = ReqSearchHotelDTO, validated with @Valid (invalid -> 400).
    // Browser: POST. QUERY also works (QueryMethodFilter passes it on as POST).
    @PostMapping("/hotels/search")
    public ResponseEntity<ResSearchHotelDTO> search(@Valid @RequestBody ReqSearchHotelDTO req) {
        return ResponseEntity.ok(this.hotelSearchDevService.search(req));
    }

    // Rebuild the Elasticsearch index: delete "hotels", recreate it with the current
    // mapping (e.g. after adding asciifolding), then copy every MySQL hotel into it.
    // Call once after a mapping change. Returns how many hotels were indexed.
    @PostMapping("/hotels/index/rebuild")
    public ResponseEntity<Map<String, Long>> rebuildIndex() {
        return ResponseEntity.ok(Map.of("indexedHotels", this.hotelDevService.rebuildIndex()));
    }

    // Copy every MySQL hotel into Elasticsearch (does not delete the index).
    // Returns how many hotels were indexed.
    @PostMapping("/hotels/reindex")
    public ResponseEntity<Long> reindex() {
        return ResponseEntity.ok(this.hotelDevService.reindexAll());
    }

    // Single hotel; indexed into Elasticsearch after commit.
    @PostMapping("/hotel")
    public ResponseEntity<Hotel> create(@RequestBody ReqCreateHotelDTO dto) throws ExceptMessage {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.hotelDevService.create(dto));
    }

    // Update without owner/permission check; re-indexed in Elasticsearch after commit.
    @PutMapping("/hotel")
    public ResponseEntity<Hotel> update(@RequestBody ReqUpdateHotelDTO dto) throws NotFound {
        return ResponseEntity.ok(this.hotelDevService.update(dto));
    }

    // DANGER (dev only): delete EVERY hotel with its rooms, media, panoramas,
    // discounts, all bookings, and the users linked to a hotel (owners/staff).
    // Users without a hotel are kept. Removed from Elasticsearch after commit.
    @DeleteMapping("/hotels/all")
    public ResponseEntity<HotelDevService.DeleteAllResult> deleteAll() {
        return ResponseEntity.ok(this.hotelDevService.deleteAll());
    }

    // Delete without owner/permission check; removed from Elasticsearch after commit.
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
