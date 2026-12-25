package com.Mini_OTA.rebuild.domain.request.Rooms;

import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

// Body của POST /api/manager/rooms và PUT /api/manager/rooms/{id} (PUT = thay
// toàn bộ, viewIds thay cả tập view). KHÔNG có hotelId: hotel của phòng luôn
// = roomType.hotel (RoomService tự gán). Setter tự trim / khử trùng.
@Getter
public class ReqRoomDTO {
    @NotBlank(message = "roomNumber is required")
    @Size(max = 20, message = "roomNumber must be at most 20 characters")
    @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "roomNumber may only contain letters, digits and '-'")
    private String roomNumber;

    @Min(value = -5, message = "floor must be between -5 and 200")
    @Max(value = 200, message = "floor must be between -5 and 200")
    private Integer floor;

    @NotNull(message = "roomTypeId is required")
    private Long roomTypeId;

    private List<Long> viewIds = new ArrayList<>();

    // null = AVAILABLE
    private RoomStatus status;

    public void setRoomNumber(String roomNumber) {
        if (roomNumber == null) {
            this.roomNumber = null;
            return;
        }
        String trimmed = roomNumber.trim();
        this.roomNumber = trimmed.isEmpty() ? null : trimmed;
    }

    public void setFloor(Integer floor) {
        this.floor = floor;
    }

    public void setRoomTypeId(Long roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public void setViewIds(List<Long> viewIds) {
        this.viewIds = viewIds == null ? new ArrayList<>()
                : new ArrayList<>(new LinkedHashSet<>(viewIds.stream().filter(Objects::nonNull).toList()));
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }
}
