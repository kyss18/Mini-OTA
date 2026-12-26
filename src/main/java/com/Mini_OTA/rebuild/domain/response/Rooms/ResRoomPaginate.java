package com.Mini_OTA.rebuild.domain.response.Rooms;

import com.Mini_OTA.rebuild.domain.Meta;
import lombok.Data;

import java.util.List;

@Data
public class ResRoomPaginate {
    Meta meta;
    List<ResRoomDetailDTO> result;
}
