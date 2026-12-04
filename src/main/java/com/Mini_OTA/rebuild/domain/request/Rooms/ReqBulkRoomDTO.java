package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

// Body của POST /api/manager/rooms/bulk — tạo nhiều phòng cùng loại/tầng/view.
// All-or-nothing: 1 số phòng đã tồn tại -> 409 liệt kê các số trùng, không lưu gì.
// roomNumbers KHÔNG tự khử trùng (trùng trong danh sách -> 400 ở service),
// chỉ trim từng phần tử.
@Getter
public class ReqBulkRoomDTO {
    @NotNull(message = "roomTypeId is required")
    private Long roomTypeId;

    @Min(value = -5, message = "floor must be between -5 and 200")
    @Max(value = 200, message = "floor must be between -5 and 200")
    private Integer floor;

    @NotEmpty(message = "roomNumbers is required")
    @Size(max = 100, message = "roomNumbers must have at most 100 items")
    private List<
            @NotBlank(message = "roomNumber is required")
            @Size(max = 20, message = "roomNumber must be at most 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "roomNumber may only contain letters, digits and '-'")
                    String> roomNumbers;

    private List<Long> viewIds = new ArrayList<>();

    public void setRoomTypeId(Long roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public void setFloor(Integer floor) {
        this.floor = floor;
    }

    public void setRoomNumbers(List<String> roomNumbers) {
        if (roomNumbers == null) {
            this.roomNumbers = null;
            return;
        }
        List<String> result = new ArrayList<>();
        for (String number : roomNumbers) {
            String trimmed = number == null ? null : number.trim();
            result.add(trimmed == null || trimmed.isEmpty() ? null : trimmed);
        }
        this.roomNumbers = result;
    }

    public void setViewIds(List<Long> viewIds) {
        this.viewIds = viewIds == null ? new ArrayList<>()
                : new ArrayList<>(new LinkedHashSet<>(viewIds.stream().filter(Objects::nonNull).toList()));
    }
}
