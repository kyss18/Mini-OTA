package com.Mini_OTA.rebuild.search.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResSearchHotelDTO {
    private SearchMatchType matchType;
    private List<ResSearchHotelItemDTO> items;
    private int page;
    private int size;
    private boolean hasNext;
}
