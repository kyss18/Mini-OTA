package com.Mini_OTA.rebuild.domain.response.Hotel;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Meta;
import lombok.Data;

import java.util.List;

@Data
public class ResHotelPaginate {
    Meta meta;
    List<ResHotelDTo> result;
}
