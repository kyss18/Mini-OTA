package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
public class ReqCreateImageDTO {
@NotNull(message = "Room id is required")
    private Long roomId;
@NotBlank(message = "Image is required")
    private String image;
}
