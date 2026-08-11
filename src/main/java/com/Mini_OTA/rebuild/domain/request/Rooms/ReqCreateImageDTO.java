package com.Mini_OTA.rebuild.domain.request.Rooms;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Data
public class ReqCreateImageDTO {

    private Long roomId;
    private List<MultipartFile> images;
}
