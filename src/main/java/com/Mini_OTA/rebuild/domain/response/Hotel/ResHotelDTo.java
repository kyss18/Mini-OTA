package com.Mini_OTA.rebuild.domain.response.Hotel;

import com.Mini_OTA.rebuild.domain.Ward;
import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResHotelDTo{
    private Long id;

    private String name;

    private String address;

    private String image;
    private String latitude;

    private String longitude;

    private Ward ward;

    private List<ResRoomDTO> rooms = new ArrayList<>();

    private BigDecimal averagePrice;

    private List<ResAmenityDTO> amenities = new ArrayList<>();
}
