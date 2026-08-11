package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class ReqCreateRoomDTO {
    @NotNull(message = "Hotel id is required")
    private Long hotelId;
    @NotBlank(message = "Room name is required")
    private String name;
    @NotNull(message = "Room price is required")
    @Positive
    private Double price;
    @NotNull(message = "Room capacity is required")
    @PositiveOrZero
    private Integer capacity;
    private MultipartFile thumbnail;
    private Boolean allowSmoking;
    private Boolean allowPets;
    private Boolean cancellationPolicy;
    private String description;
}
