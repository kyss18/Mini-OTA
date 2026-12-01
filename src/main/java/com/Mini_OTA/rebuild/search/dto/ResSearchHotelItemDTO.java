package com.Mini_OTA.rebuild.search.dto;

import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import lombok.Data;

// One hotel in a search result. lat/lon are for drawing map markers.
@Data
public class ResSearchHotelItemDTO {
    private Long hotelId;
    private String name;
    private String address;
    private String wardId;
    private String wardName;
    private String provinceId;
    private String provinceName;
    // null when the hotel has no coordinates
    private Double lat;
    private Double lon;
    // Distance from the map center in km; only for NEARBY, null otherwise.
    private Double distanceKm;

    public static ResSearchHotelItemDTO from(HotelsDocuments d, Double distanceKm) {
        ResSearchHotelItemDTO item = new ResSearchHotelItemDTO();
        item.setHotelId(d.getHotelId() != null ? d.getHotelId() : Long.valueOf(d.getId()));
        item.setName(d.getName());
        item.setAddress(d.getAddress());
        item.setWardId(d.getWardId());
        item.setWardName(d.getWardName());
        item.setProvinceId(d.getProvinceId());
        item.setProvinceName(d.getProvinceName());
        if (d.getLocation() != null) {
            item.setLat(d.getLocation().getLat());
            item.setLon(d.getLocation().getLon());
        }
        item.setDistanceKm(distanceKm);
        return item;
    }
}
