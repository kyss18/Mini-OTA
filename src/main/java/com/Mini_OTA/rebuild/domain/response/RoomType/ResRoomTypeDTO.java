package com.Mini_OTA.rebuild.domain.response.RoomType;

import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.domain.response.View.ResViewDTO;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ResRoomTypeDTO {
    private Long id;
    private String name;
    private BigDecimal price;
    private Integer capacity;
    private Boolean allowSmoking;
    private Boolean allowPets;
    private Boolean cancellationPolicy;
    private String description;
    private String thumbnail;
    private List<ResAmenityDTO> amenities = new ArrayList<>();
    private List<ResViewDTO> views = new ArrayList<>();
    private Long totalRooms;
    private Long availableRooms;
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();
}
