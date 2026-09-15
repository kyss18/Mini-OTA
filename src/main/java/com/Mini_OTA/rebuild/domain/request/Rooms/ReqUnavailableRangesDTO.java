package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ReqUnavailableRangesDTO {
    @NotEmpty(message = "roomIds is required")
    private List<Long> roomIds;
}
