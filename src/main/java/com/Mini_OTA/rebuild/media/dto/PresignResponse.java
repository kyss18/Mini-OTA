package com.Mini_OTA.rebuild.media.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PresignResponse {
    private String uploadUrl;
    private String key;
    private String mediaId;
}
