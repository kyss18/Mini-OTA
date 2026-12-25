package com.Mini_OTA.rebuild.search.dto;

import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import lombok.Data;

@Data
public class ResSearchHotelItemDTO {
    private Long hotelId;
    private String name;
    private String address;
    private String wardId;
    private String wardName;
    private String provinceId;
    private String provinceName;
    private Double lat;
    private Double lon;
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
