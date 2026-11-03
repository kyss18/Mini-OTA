package com.Mini_OTA.rebuild.domain.request.Tour;

import jakarta.validation.constraints.NotBlank;

// entry = true: chuyển vai trò "scene mở đầu" sang scene này (scene entry cũ
// trong cùng phạm vi tự bị bỏ cờ). entry = false/null: không đổi.
public record UpdateSceneRequest(
        @NotBlank(message = "nameVi is required") String nameVi,
        String nameEn,
        Boolean entry,
        Integer sortOrder,
        // null = không đổi. Xem PanoramaScene.heading.
        Double heading) {
}
