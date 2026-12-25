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
    private boolean outsideMapArea;

    public ResSearchHotelDTO(SearchMatchType matchType, List<ResSearchHotelItemDTO> items,
                             int page, int size, boolean hasNext) {
        this(matchType, items, page, size, hasNext, false);
    }
}
