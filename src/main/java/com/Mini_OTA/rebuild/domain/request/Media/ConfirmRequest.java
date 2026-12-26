package com.Mini_OTA.rebuild.domain.request.Media;

import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ConfirmRequest {
    @NotBlank(message = "mediaId is required")
    private String mediaId;

    @NotNull(message = "ownerType is required")
    private MediaOwnerType ownerType;

    @NotNull(message = "ownerId is required")
    private Long ownerId;

    @NotNull(message = "kind is required")
    private MediaKind kind;

    @NotBlank(message = "key is required")
    private String key;

    private Integer sortOrder;
}
