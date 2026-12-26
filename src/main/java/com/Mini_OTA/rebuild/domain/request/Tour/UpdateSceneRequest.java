package com.Mini_OTA.rebuild.domain.request.Tour;

import jakarta.validation.constraints.NotBlank;

public record UpdateSceneRequest(
        @NotBlank(message = "nameVi is required") String nameVi,
        String nameEn,
        Boolean entry,
        Integer sortOrder,
        // null = không đổi. Xem PanoramaScene.heading.
        Double heading) {
}
