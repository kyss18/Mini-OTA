package com.Mini_OTA.rebuild.controller.Hotels;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqUpdateHotelDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelPaginate;
import com.Mini_OTA.rebuild.repository.ProvinceRepository;
import com.Mini_OTA.rebuild.service.HotelService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import com.turkraft.springfilter.boot.Filter;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/")
public class HotelController {
    private final HotelService hotelService;
    private final ProvinceRepository provinceRepository;
    public HotelController(HotelService hotelService, ProvinceRepository provinceRepository) {
        this.hotelService = hotelService;
        this.provinceRepository = provinceRepository;
    }
    @PostMapping("/hotels")
    @PreAuthorize("hasAuthority('HOTEL_CREATE')")
    @ResponseBody
    public ResponseEntity <Hotel> create(@Valid  @RequestBody ReqCreateHotelDTO reqCreateHotelDTO) throws ExceptMessage,Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.hotelService.create(reqCreateHotelDTO));
    }
    @PutMapping("/hotels")
    @PreAuthorize("hasAnyAuthority('HOTEL_UPDATE_OWN', 'HOTEL_UPDATE_ALL')")
    @ResponseBody
    public ResponseEntity<Hotel> uploadHotelImg(@Valid @RequestBody ReqUpdateHotelDTO reqUpdateHotelDTO) throws Exception{

        return ResponseEntity.ok(this.hotelService.update_hotel(reqUpdateHotelDTO));
    }
//    @GetMapping("/hotels/{id}/thumbnail")
//    @ResponseBody
//    public ResponseEntity<Resource> getHotelImg(@PathVariable("id") Long id) throws ExceptMessage {
//        return this.hotelService.getImg(id);
//    }
    // Cổng /partner: hotel của owner/staff đang đăng nhập. Khai báo trước /hotels/{id}
    // cho dễ đọc — Spring vốn ưu tiên đường dẫn cố định hơn biến đường dẫn.
    @GetMapping("/hotels/me")
    @PreAuthorize("hasAuthority('HOTEL_READ')")
    @ResponseBody
    @ApiMessage("Get my hotel")
    public ResponseEntity<ResHotelDTo> getMine() throws ExceptMessage {
        return ResponseEntity.ok(this.hotelService.getMine());
    }

    // Public — khách chưa đăng nhập vẫn xem được khách sạn (chỉ chặn ở
    // SecurityConfig.PUBLIC_GET_ENDPOINTS theo GET, không phải mở toang
    // @PreAuthorize kiểu path chung, POST/PUT/DELETE /hotels vẫn giữ nguyên).
    // Công khai nhờ "/api/v1/hotels/*" trong SecurityConfig.PUBLIC_GET_ENDPOINTS.
    @GetMapping("/hotels/nearby")
    @ResponseBody
    public ResponseEntity<List<ResHotelDTo>> nearby(@RequestParam double lat, @RequestParam double lng,
                                                    @RequestParam(defaultValue = "10") double radiusKm,
                                                    @RequestParam(required = false) String query) throws ExceptMessage {
        return ResponseEntity.ok(this.hotelService.getNearby(lat, lng, radiusKm, query));
    }

    @GetMapping("/hotels/{id}")
    @ResponseBody
    public ResponseEntity< ResHotelDTo> getById(@PathVariable Long id) throws ExceptMessage {
        return ResponseEntity.ok(this.hotelService.getById(id));
    }

    @GetMapping("/hotels")
    @ResponseBody
    public ResHotelPaginate hotelPaginate(@Filter Specification<Hotel> specification, Pageable pageable) throws ExceptMessage {
        return this.hotelService.getAll(specification,pageable);
    }
    @DeleteMapping("/hotels/{id}")
    @PreAuthorize("hasAnyAuthority('HOTEL_DELETE_OWN', 'HOTEL_DELETE_ALL')")
    @ResponseBody
    @ApiMessage("Delete a hotel")
    public ResponseEntity<Void> delete_hotel(@PathVariable("id") Long id) throws IOException,ExceptMessage {
        this.hotelService.delete_hotel(id);
        return ResponseEntity.ok().build();
    }
}
