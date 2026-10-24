package com.Mini_OTA.rebuild.domain.response.Discount;

import com.Mini_OTA.rebuild.domain.Meta;
import lombok.Data;

import java.util.List;

@Data
public class ResDiscountPaginate {
    private Meta meta;
    private List<ResDiscountDTO> result;
}
