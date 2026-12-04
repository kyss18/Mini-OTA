package com.Mini_OTA.rebuild.domain.request.Hotels;

import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

// Body của PUT /api/manager/hotel/amenities — thay TOÀN BỘ tiện nghi của hotel
// đang quản lý. Chỉ nhận tiện nghi scope = HOTEL. null/[] = xoá hết.
@Getter
public class ReqHotelAmenitiesDTO {
    private List<Long> amenityIds = new ArrayList<>();

    public void setAmenityIds(List<Long> amenityIds) {
        this.amenityIds = amenityIds == null ? new ArrayList<>()
                : new ArrayList<>(new LinkedHashSet<>(amenityIds.stream().filter(Objects::nonNull).toList()));
    }
}
