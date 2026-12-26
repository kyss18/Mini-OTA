package com.Mini_OTA.rebuild.domain.response.Rooms;

import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.View.ResViewDTO;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ResRoomDetailDTO {
    private Long id;
    private String roomNumber;
    private Integer floor;
    private RoomStatus status;
    private ResRoomTypeDTO roomType;
    private List<ResViewDTO> views = new ArrayList<>();

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "America/Los_Angeles")
    private Instant createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Instant updatedAt;
    private String createdBy;
    private String updatedBy;

    private List<ResDiscountTagDTO> discounts = new ArrayList<>();

    private Boolean wishlisted;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate minDate;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate maxDate;

    private List<ResUnavailableRange> unavailableRanges;
}
