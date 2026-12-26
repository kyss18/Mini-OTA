package com.Mini_OTA.rebuild.domain.request.Tour;

import com.Mini_OTA.rebuild.util.constant.HotspotType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SaveHotspotsRequest(@NotNull @Valid List<HotspotInput> hotspots) {

    public record HotspotInput(
            @NotNull(message = "type is required") HotspotType type,
            double yaw,
            double pitch,
            @NotBlank(message = "nameVi is required") String nameVi,
            String nameEn,
            String descriptionVi,
            String descriptionEn,
            String targetSceneId) {
    }
}
