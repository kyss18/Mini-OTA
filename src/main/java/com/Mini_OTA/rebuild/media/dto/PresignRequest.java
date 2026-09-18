package com.Mini_OTA.rebuild.media.dto;

import com.Mini_OTA.rebuild.media.MediaKind;
import com.Mini_OTA.rebuild.media.MediaOwnerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PresignRequest {
    @NotNull(message = "ownerType is required")
    private MediaOwnerType ownerType;

    @NotNull(message = "ownerId is required")
    private Long ownerId;

    @NotNull(message = "kind is required")
    private MediaKind kind;

    @NotBlank(message = "contentType is required")
    private String contentType;
}
