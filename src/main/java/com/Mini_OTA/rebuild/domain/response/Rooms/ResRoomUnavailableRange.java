package com.Mini_OTA.rebuild.domain.response.Rooms;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResRoomUnavailableRange {
    private Long roomId;
    private List<ResUnavailableRange> unavailableRanges;
}
