package com.Mini_OTA.rebuild.domain.response.Discount;

import com.Mini_OTA.rebuild.domain.Meta;
import lombok.Data;

import java.util.List;

// GET /api/v1/discounts — cùng shape phân trang như ResHotelPaginate/ResRoomPaginate.
@Data
public class ResDiscountPaginate {
    Meta meta;
    List<ResDiscountDTO> result;
}
