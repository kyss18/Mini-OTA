package com.Mini_OTA.rebuild.domain.response.Rooms;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

// Một phần tử của response POST /api/v1/rooms/unavailable-ranges: các khoảng
// ngày không đặt được của 1 room, đã cắt (clamp) về không sớm hơn hôm nay.
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResRoomUnavailableRange {
    private Long roomId;
    private List<ResUnavailableRange> unavailableRanges;
}
