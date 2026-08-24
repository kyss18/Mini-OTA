package com.Mini_OTA.rebuild.domain.response.Hotel;

import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.Ward;
import com.Mini_OTA.rebuild.domain.response.Province.ProvinceResponseDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResHotelDTo{
    private Long id;

    private String name;

    private String address;

    private String image;
    private String latitude;

    private String longitude;

    private Ward ward;

    private List<Room> rooms;
}
