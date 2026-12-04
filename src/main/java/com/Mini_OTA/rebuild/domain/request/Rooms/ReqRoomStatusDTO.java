package com.Mini_OTA.rebuild.domain.request.Rooms;

import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// Body của PATCH /api/manager/rooms/{id}/status.
@Data
public class ReqRoomStatusDTO {
    @NotNull(message = "status is required")
    private RoomStatus status;
}
