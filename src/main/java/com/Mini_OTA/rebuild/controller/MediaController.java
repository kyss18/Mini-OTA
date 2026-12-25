package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.domain.request.Media.ConfirmRequest;
import com.Mini_OTA.rebuild.domain.request.Media.PresignRequest;
import com.Mini_OTA.rebuild.domain.response.Media.PresignResponse;
import com.Mini_OTA.rebuild.service.MediaService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {
    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @PostMapping("/presign")
    @PreAuthorize("hasAnyAuthority('HOTEL_UPDATE_OWN','HOTEL_UPDATE_ALL','ROOM_IMAGE_CREATE')")
    @ApiMessage("Presign a media upload URL")
    public ResponseEntity<PresignResponse> presign(@Valid @RequestBody PresignRequest req) throws Exception {
        return ResponseEntity.ok(mediaService.presign(req));
    }

    @PostMapping("/confirm")
    @PreAuthorize("hasAnyAuthority('HOTEL_UPDATE_OWN','HOTEL_UPDATE_ALL','ROOM_IMAGE_CREATE')")
    @ApiMessage("Confirm a media upload")
    public ResponseEntity<MediaAsset> confirm(@Valid @RequestBody ConfirmRequest req) throws Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.confirm(req));
    }

    @GetMapping
    public ResponseEntity<List<MediaAsset>> list(
            @RequestParam MediaOwnerType ownerType,
            @RequestParam Long ownerId,
            @RequestParam(required = false) MediaKind kind) {
        return ResponseEntity.ok(mediaService.list(ownerType, ownerId, kind));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('HOTEL_UPDATE_OWN','HOTEL_UPDATE_ALL','ROOM_IMAGE_DELETE')")
    @ApiMessage("Delete a media asset")
    public ResponseEntity<Void> delete(@PathVariable("id") String id,
                                       @RequestParam(defaultValue = "false") boolean cascade) throws Exception {
        mediaService.delete(id, cascade);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/orphans")
    @PreAuthorize("hasAuthority('HOTEL_DELETE_ALL')")
    @ApiMessage("List orphaned media assets")
    public ResponseEntity<List<MediaAsset>> orphans() {
        return ResponseEntity.ok(mediaService.findOrphans());
    }

    @DeleteMapping("/orphans")
    @PreAuthorize("hasAuthority('HOTEL_DELETE_ALL')")
    @ApiMessage("Purge orphaned media assets")
    public ResponseEntity<Map<String, Integer>> purgeOrphans() {
        return ResponseEntity.ok(Map.of("deleted", mediaService.purgeOrphans()));
    }
}
