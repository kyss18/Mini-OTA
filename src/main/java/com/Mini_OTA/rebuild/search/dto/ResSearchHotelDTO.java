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
    // true when nothing matched inside the visible map, so the name was searched
    // across the whole country instead (only with no province/ward selected).
    // The frontend should move the map to the returned items.
    private boolean outsideMapArea;

    public ResSearchHotelDTO(SearchMatchType matchType, List<ResSearchHotelItemDTO> items,
                             int page, int size, boolean hasNext) {
        this(matchType, items, page, size, hasNext, false);
    }
}
