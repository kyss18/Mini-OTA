package com.Mini_OTA.rebuild.domain.request.Rooms;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.RoomType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ReqCreateRoomDTO {
    @NotNull(message = "Hotel id is required")
    private Long hotelId;
    @NotBlank(message = "Room name is required")
    private String name;
    @NotNull(message = "Room price is required")
    @Positive
    private BigDecimal price;
    @NotNull(message = "Room capacity is required")
    @PositiveOrZero
    private Integer capacity;
    @NotNull(message = "Policy is required")
    private Boolean allowSmoking;
    @NotNull(message = "Policy is required")
    private Boolean allowPets;
    @NotNull(message = "Thumbnail is required")
    private String thumbnail;
    @NotNull(message = "Policy is required")
    private Boolean cancellationPolicy;
    @NotNull(message = "Description is required")
    private String description;
    @NotNull (message = "Room type is required")
    private RoomType roomType;
    @NotNull (message = "Amenities is required")
    private List<Long> amenities_id;
    @NotNull (message = "Views is required")
    private List<Long> viewIds;
    private List<Long> discount_id;
}
