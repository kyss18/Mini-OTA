package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ReqUpdateRoomDTO {
    @NotNull(message = "Room id is required")
    private Long roomId;
    @NotBlank(message = "Room name is required")
    private String name;
    @NotNull(message = "Room price is required")
    @Positive
    private BigDecimal price;
    @PositiveOrZero
    @NotNull(message = "Room capacity is required")
    private Integer capacity;
    @NotNull(message = "Room image is required")
    private String thumbnail;
    @NotNull(message = "Policy is required")
    private Boolean allowSmoking;
    @NotNull(message = "Policy is required")
    private Boolean allowPets;
    private Boolean cancellationPolicy;
    private String description;
    private List<Long> amenities_id;
    private List<Long> viewIds;
    private List<Long> discount_id;
}
