package com.Mini_OTA.rebuild.controller;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.HotelDocument;
import com.Mini_OTA.rebuild.repository.HotelSearchRepository;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {
    private final HotelSearchRepository hotelSearchRepository;

    public HelloController(HotelSearchRepository hotelSearchRepository) {
        this.hotelSearchRepository = hotelSearchRepository;
    }

    @GetMapping("/hi")
    @ResponseBody
    @ApiMessage("hello")
    public ResponseEntity<HotelDocument> hello() throws ExceptMessage{
        HotelDocument hotel = new HotelDocument();
        hotel.setId("2");
        hotel.setName("Ocean Hotel");
        hotel.setCity("Da Nang");
        hotel.setPrice(80.0);
       return ResponseEntity.ok(this.hotelSearchRepository.save(hotel));
    }
}
