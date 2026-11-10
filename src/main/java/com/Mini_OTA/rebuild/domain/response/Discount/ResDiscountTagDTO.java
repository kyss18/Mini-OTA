package com.Mini_OTA.rebuild.domain.response.Discount;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Tag khuyến mãi trên Room trả cho khách (docs/modules/Discount/DISCOUNT_API.md
// mục 4): GET /hotels/{id} rooms[], GET /rooms/{id}, GET /hotel/{id}/rooms,
// wishlist.
@Data
public class ResDiscountTagDTO {
    private Long id;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private LocalDate startDate;
    private LocalDate endDate;

    public static ResDiscountTagDTO from(Discounts d) {
        ResDiscountTagDTO dto = new ResDiscountTagDTO();
        dto.setId(d.getId());
        dto.setName(d.getName());
        dto.setDiscountValue(d.getDiscountValue());
        dto.setDiscountUnit(d.getDiscountUnit());
        dto.setStartDate(d.getStartDate());
        dto.setEndDate(d.getEndDate());
        return dto;
    }

    // rows = kết quả RoomRepository.findDiscountTagsByRoomIds: mỗi dòng là
    // {Long roomId, Discounts discount}. Gom theo roomId, giữ thứ tự query.
    public static Map<Long, List<ResDiscountTagDTO>> groupByRoom(List<Object[]> rows) {
        Map<Long, List<ResDiscountTagDTO>> result = new HashMap<>();
        if (rows == null) {
            return result;
        }
        for (Object[] row : rows) {
            Long roomId = (Long) row[0];
            Discounts discount = (Discounts) row[1];
            result.computeIfAbsent(roomId, k -> new ArrayList<>()).add(from(discount));
        }
        return result;
    }
}
