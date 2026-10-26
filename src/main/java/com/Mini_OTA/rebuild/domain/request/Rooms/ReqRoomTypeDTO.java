package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

// Body tạo (POST /hotels/{hotelId}/room-types) và sửa (PUT /room-types/{id}) loại
// phòng. amenityIds / viewIds là danh sách ĐẦY ĐỦ (thay thế toàn bộ, không phải
// thêm/bớt từng món).
@Data
public class ReqRoomTypeDTO {
    @NotBlank(message = "Room type name is required")
    @Size(max = 100, message = "Room type name must be at most 100 characters")
    private String roomTypeName;
    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    private Integer capacity;
    private Boolean allowSmoking = false;
    private Boolean allowPets = false;
    private Boolean cancellationPolicy = false;
    private List<Long> amenityIds = new ArrayList<>();
    private List<Long> viewIds = new ArrayList<>();
}
