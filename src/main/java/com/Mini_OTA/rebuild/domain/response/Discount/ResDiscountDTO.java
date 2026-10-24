package com.Mini_OTA.rebuild.domain.response.Discount;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// Đối tượng Discount trả cho mọi API quản trị (wen-go/docs/DISCOUNT_API.md mục 2).
@Data
public class ResDiscountDTO {
    private Long id;
    private Long hotelId;
    private String hotelName;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean active;
    private List<Long> roomIds;
    private Instant createdAt;
    private Instant updatedAt;
    private String createdBy;

    public static ResDiscountDTO from(Discounts d) {
        ResDiscountDTO res = new ResDiscountDTO();
        res.setId(d.getId());
        res.setHotelId(d.getHotel().getId());
        res.setHotelName(d.getHotel().getName());
        res.setName(d.getName());
        res.setDiscountValue(d.getDiscountValue());
        res.setDiscountUnit(d.getUnit());
        res.setStartDate(d.getStartDate());
        res.setEndDate(d.getEndDate());
        res.setActive(d.getActive());
        res.setRoomIds(d.getRooms().stream().map(Room::getId).sorted().toList());
        res.setCreatedAt(d.getCreatedAt());
        res.setUpdatedAt(d.getUpdatedAt());
        res.setCreatedBy(d.getCreatedBy());
        return res;
    }
}
