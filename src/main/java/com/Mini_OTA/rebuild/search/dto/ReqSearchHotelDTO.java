package com.Mini_OTA.rebuild.search.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

// Body of POST /api/v1/dev/hotels/search, exactly what the frontend sends.
//
// The frontend always sends EVERY field and uses null for a missing value, so every
// field is a wrapper type: null means "not sent", never 0. Unknown fields (e.g. "zoom")
// are ignored. Validated with @Valid in the controller (400 via Global_exception).
//
// Frontend map note: Mapbox / MapLibre give `center` as [lon, lat], so the frontend
// sends centerLat = center[1], centerLon = center[0]. Bounds come from map.getBounds():
// north = getNorth(), south = getSouth(), east = getEast(), west = getWest().
//
// provinceId / wardId are Vietnamese administrative codes with leading zeros
// ("01", "00004"): keep them as strings, never parse them to numbers.
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReqSearchHotelDTO {
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    // "Search by hotel name..." input. Null / blank -> BROWSE.
    private String name;
    // Province / City and Ward / Commune dropdowns.
    private String provinceId;
    private String wardId;

    // Visible map bounds: all 4 or none.
    @DecimalMin(value = "-90", message = "north must be between -90 and 90")
    @DecimalMax(value = "90", message = "north must be between -90 and 90")
    private Double north;
    @DecimalMin(value = "-90", message = "south must be between -90 and 90")
    @DecimalMax(value = "90", message = "south must be between -90 and 90")
    private Double south;
    @DecimalMin(value = "-180", message = "east must be between -180 and 180")
    @DecimalMax(value = "180", message = "east must be between -180 and 180")
    private Double east;
    @DecimalMin(value = "-180", message = "west must be between -180 and 180")
    @DecimalMax(value = "180", message = "west must be between -180 and 180")
    private Double west;

    // Map center: both or none. Only used for NEARBY results, never as a filter.
    @DecimalMin(value = "-90", message = "centerLat must be between -90 and 90")
    @DecimalMax(value = "90", message = "centerLat must be between -90 and 90")
    private Double centerLat;
    @DecimalMin(value = "-180", message = "centerLon must be between -180 and 180")
    @DecimalMax(value = "180", message = "centerLon must be between -180 and 180")
    private Double centerLon;

    // null -> page 0, size 20
    @Min(value = 0, message = "page must be >= 0")
    private Integer page;
    @Min(value = 1, message = "size must be between 1 and " + MAX_SIZE)
    @Max(value = MAX_SIZE, message = "size must be between 1 and " + MAX_SIZE)
    private Integer size;

    // ---- helpers (never part of the JSON) ----

    @JsonIgnore
    public boolean hasViewport() {
        return north != null && south != null && east != null && west != null;
    }

    @JsonIgnore
    public boolean hasCenter() {
        return centerLat != null && centerLon != null;
    }

    @JsonIgnore
    public int pageOrDefault() {
        return page != null ? page : DEFAULT_PAGE;
    }

    @JsonIgnore
    public int sizeOrDefault() {
        return size != null ? size : DEFAULT_SIZE;
    }

    // ---- cross-field rules (Bean Validation reads these as properties) ----

    @JsonIgnore
    @AssertTrue(message = "Send all four map bounds (north, south, east, west) or none")
    public boolean isViewportAllOrNone() {
        int sent = (north != null ? 1 : 0) + (south != null ? 1 : 0) + (east != null ? 1 : 0) + (west != null ? 1 : 0);
        return sent == 0 || sent == 4;
    }

    @JsonIgnore
    @AssertTrue(message = "south must be less than north")
    public boolean isSouthBelowNorth() {
        return north == null || south == null || south < north;
    }

    @JsonIgnore
    @AssertTrue(message = "Send both centerLat and centerLon or neither")
    public boolean isCenterBothOrNone() {
        return (centerLat == null) == (centerLon == null);
    }
}
