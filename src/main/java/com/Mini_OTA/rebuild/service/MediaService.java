package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.PanoramaConfirmedEvent;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Media.ConfirmRequest;
import com.Mini_OTA.rebuild.domain.request.Media.PresignRequest;
import com.Mini_OTA.rebuild.domain.response.Media.PresignResponse;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.MediaAssetRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class MediaService {
    private static final Map<String, String> EXTENSION_BY_CONTENT_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif"
    );

    private final S3Presigner s3Presigner;
    private final S3Client s3Client;
    private final MediaAssetRepository mediaAssetRepository;
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final UserRepository userRepository;
    private final AuthorizeUtil authorizeUtil;
    private final ApplicationEventPublisher eventPublisher;
    private final List<MediaDeleteHook> deleteHooks;

    private static final Logger log = LoggerFactory.getLogger(MediaService.class);

    @Value("${r2.bucket}")
    private String bucket;

    @Value("${r2.public-base-url}")
    private String publicBaseUrl;

    public MediaService(@Lazy S3Presigner s3Presigner, @Lazy S3Client s3Client, MediaAssetRepository mediaAssetRepository,
                         HotelRepository hotelRepository, RoomRepository roomRepository, RoomTypeRepository roomTypeRepository,
                         UserRepository userRepository, AuthorizeUtil authorizeUtil,
                         ApplicationEventPublisher eventPublisher, List<MediaDeleteHook> deleteHooks) {
        this.s3Presigner = s3Presigner;
        this.s3Client = s3Client;
        this.mediaAssetRepository = mediaAssetRepository;
        this.hotelRepository = hotelRepository;
        this.roomRepository = roomRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.userRepository = userRepository;
        this.authorizeUtil = authorizeUtil;
        this.eventPublisher = eventPublisher;
        this.deleteHooks = deleteHooks;
    }

    public PresignResponse presign(PresignRequest req) throws Exception {
        assertKindAllowed(req.getOwnerType(), req.getKind());
        assertCanEdit(req.getOwnerType(), req.getOwnerId(), "ROOM_IMAGE_CREATE");

        String extension = EXTENSION_BY_CONTENT_TYPE.get(req.getContentType());
        if (extension == null) {
            throw new ExceptMessage("Unsupported content type: " + req.getContentType());
        }

        String mediaId = UUID.randomUUID().toString();
        long hotelId = resolveHotelId(req.getOwnerType(), req.getOwnerId());
        String key = buildKey(req.getOwnerType(), req.getOwnerId(), req.getKind(), hotelId, mediaId, extension);

        PutObjectRequest putReq = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(req.getContentType())
                .build();

        PresignedPutObjectRequest presigned = s3Presigner.presignPutObject(PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(5))
                .putObjectRequest(putReq)
                .build());

        return new PresignResponse(presigned.url().toString(), key, mediaId);
    }

    public MediaAsset confirm(ConfirmRequest req) throws Exception {
        assertKindAllowed(req.getOwnerType(), req.getKind());
        assertCanEdit(req.getOwnerType(), req.getOwnerId(), "ROOM_IMAGE_CREATE");

        long hotelId = resolveHotelId(req.getOwnerType(), req.getOwnerId());
        String extension = extensionOf(req.getKey());
        String expectedKey = buildKey(req.getOwnerType(), req.getOwnerId(), req.getKind(), hotelId, req.getMediaId(), extension);
        if (!expectedKey.equals(req.getKey())) {
            throw new ExceptMessage("Key không khớp với owner/kind đã presign");
        }

        if (req.getKind() == MediaKind.THUMBNAIL) {
            replaceExistingThumbnail(req.getOwnerType(), req.getOwnerId(), req.getKey());
        }

        MediaAsset asset = new MediaAsset();
        asset.setId(req.getMediaId());
        asset.setOwnerType(req.getOwnerType());
        asset.setOwnerId(req.getOwnerId());
        asset.setKind(req.getKind());
        asset.setObjectKey(req.getKey());
        String baseUrl = publicBaseUrl.replaceAll("/+$", "") + "/" + req.getKey();
        asset.setUrl(req.getKind() == MediaKind.THUMBNAIL ? baseUrl + "?v=" + System.currentTimeMillis() : baseUrl);
        asset.setSortOrder(req.getKind() == MediaKind.PANORAMA ? nextPanoramaSortOrder(req.getOwnerType(), req.getOwnerId()) : 0);
        MediaAsset saved = mediaAssetRepository.save(asset);

        if (req.getKind() == MediaKind.THUMBNAIL) {
            writeBackLegacyThumbnail(req.getOwnerType(), req.getOwnerId(), saved.getUrl());
        } else {
            eventPublisher.publishEvent(new PanoramaConfirmedEvent(saved.getId()));
        }
        return saved;
    }

    public List<MediaAsset> list(MediaOwnerType ownerType, Long ownerId, MediaKind kind) {
        return kind == null
                ? mediaAssetRepository.findByOwnerTypeAndOwnerIdOrderBySortOrderAsc(ownerType, ownerId)
                : mediaAssetRepository.findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(ownerType, ownerId, kind);
    }

    @Transactional
    public void delete(String mediaId, boolean cascade) throws Exception {
        MediaAsset asset = mediaAssetRepository.findById(mediaId)
                .orElseThrow(() -> new NotFound("Media not found"));
        assertCanEdit(asset.getOwnerType(), asset.getOwnerId(), "ROOM_IMAGE_DELETE");

        if (!cascade) {
            List<String> blockers = deleteHooks.stream().flatMap(h -> h.findBlockers(asset).stream()).toList();
            if (!blockers.isEmpty()) {
                throw new Confict(blockers);
            }
        }

        mediaAssetRepository.delete(asset);
        mediaAssetRepository.flush();
        deleteHooks.forEach(h -> h.onDeleted(asset));
        if (asset.getKind() == MediaKind.THUMBNAIL) {
            writeBackLegacyThumbnail(asset.getOwnerType(), asset.getOwnerId(), "");
        }
        deleteObjectAfterCommit(asset.getObjectKey());
    }

    public List<String> findOwnerBlockers(MediaOwnerType ownerType, Long ownerId) {
        return deleteHooks.stream().flatMap(h -> h.findOwnerBlockers(ownerType, ownerId).stream()).toList();
    }

    @Transactional
    public void deleteAllOfOwner(MediaOwnerType ownerType, Long ownerId) {
        List<MediaAsset> assets = mediaAssetRepository.findByOwnerTypeAndOwnerIdOrderBySortOrderAsc(ownerType, ownerId);
        if (assets.isEmpty()) {
            return;
        }
        mediaAssetRepository.deleteAll(assets);
        mediaAssetRepository.flush();
        deleteObjectsAfterCommit(assets.stream().map(MediaAsset::getObjectKey).toList());
    }

    public List<MediaAsset> findOrphans() {
        List<MediaAsset> orphans = new ArrayList<>(mediaAssetRepository.findOrphansOfHotels());
        orphans.addAll(mediaAssetRepository.findOrphansOfRooms());
        orphans.addAll(mediaAssetRepository.findOrphansOfRoomTypes());
        return orphans;
    }

    @Transactional
    public int purgeOrphans() {
        List<MediaAsset> orphans = findOrphans();
        if (orphans.isEmpty()) {
            return 0;
        }
        mediaAssetRepository.deleteAll(orphans);
        mediaAssetRepository.flush();
        deleteObjectsAfterCommit(orphans.stream().map(MediaAsset::getObjectKey).toList());
        return orphans.size();
    }

    public void syncLegacyThumbnailsFromMediaAssets() {
        for (MediaAsset asset : mediaAssetRepository.findByKind(MediaKind.THUMBNAIL)) {
            boolean alreadySynced = switch (asset.getOwnerType()) {
                case HOTEL -> hotelRepository.findById(asset.getOwnerId()).map(h -> asset.getUrl().equals(h.getImage())).orElse(true);
                case ROOM_TYPE -> roomTypeRepository.findById(asset.getOwnerId()).map(rt -> asset.getUrl().equals(rt.getThumbnail())).orElse(true);
                case ROOM -> true;
            };
            if (!alreadySynced) {
                writeBackLegacyThumbnail(asset.getOwnerType(), asset.getOwnerId(), asset.getUrl());
            }
        }
    }

    private void writeBackLegacyThumbnail(MediaOwnerType ownerType, Long ownerId, String url) {
        if (ownerType == MediaOwnerType.HOTEL) {
            hotelRepository.findById(ownerId).ifPresent(h -> {
                h.setImage(url);
                hotelRepository.save(h);
            });
        } else if (ownerType == MediaOwnerType.ROOM_TYPE) {
            roomTypeRepository.findById(ownerId).ifPresent(rt -> {
                rt.setThumbnail(url == null || url.isEmpty() ? null : url);
                roomTypeRepository.save(rt);
            });
        }
    }

    private void replaceExistingThumbnail(MediaOwnerType ownerType, Long ownerId, String newKey) {
        for (MediaAsset old : mediaAssetRepository.findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(ownerType, ownerId, MediaKind.THUMBNAIL)) {
            if (newKey.equals(old.getObjectKey())) {
                mediaAssetRepository.delete(old);
            } else {
                deleteAssetAndObject(old);
            }
        }
    }

    private void deleteAssetAndObject(MediaAsset asset) {
        mediaAssetRepository.delete(asset);
        deleteObjectAfterCommit(asset.getObjectKey());
    }

    private void deleteObjectAfterCommit(String key) {
        runAfterCommit(() -> deleteObjectQuietly(key));
    }

    private void deleteObjectQuietly(String key) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        } catch (Exception e) {
            log.warn("Không xoá được object R2 {}: {}", key, e.getMessage());
        }
    }

    private void deleteObjectsAfterCommit(Collection<String> keys) {
        if (keys.isEmpty()) {
            return;
        }
        List<String> all = List.copyOf(keys);
        runAfterCommit(() -> {
            for (int from = 0; from < all.size(); from += 1000) {
                List<String> chunk = all.subList(from, Math.min(from + 1000, all.size()));
                try {
                    Delete delete = Delete.builder()
                            .objects(chunk.stream().map(k -> ObjectIdentifier.builder().key(k).build()).toList())
                            .quiet(true)
                            .build();
                    s3Client.deleteObjects(DeleteObjectsRequest.builder().bucket(bucket).delete(delete).build())
                            .errors()
                            .forEach(err -> log.warn("Không xoá được object R2 {}: {}", err.key(), err.message()));
                } catch (Exception e) {
                    log.warn("Xoá hàng loạt {} object R2 lỗi ({}), thử từng object", chunk.size(), e.getMessage());
                    chunk.forEach(this::deleteObjectQuietly);
                }
            }
        });
    }

    private void runAfterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private int nextPanoramaSortOrder(MediaOwnerType ownerType, Long ownerId) {
        return mediaAssetRepository
                .findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(ownerType, ownerId, MediaKind.PANORAMA)
                .size();
    }

    private long resolveHotelId(MediaOwnerType ownerType, Long ownerId) throws NotFound {
        if (ownerType == MediaOwnerType.HOTEL) {
            return ownerId;
        }
        if (ownerType == MediaOwnerType.ROOM_TYPE) {
            RoomType roomType = roomTypeRepository.findById(ownerId).orElseThrow(() -> new NotFound("Room type not found"));
            return roomType.getHotel().getId();
        }
        Room room = roomRepository.findById(ownerId).orElseThrow(() -> new NotFound("Room not found"));
        return room.getHotel().getId();
    }

    private String buildKey(MediaOwnerType ownerType, Long ownerId, MediaKind kind, long hotelId, String mediaId, String extension) {
        if (ownerType == MediaOwnerType.HOTEL) {
            return kind == MediaKind.THUMBNAIL
                    ? "hotels/%d/thumbnail.%s".formatted(hotelId, extension)
                    : "hotels/%d/panorama/%s.%s".formatted(hotelId, mediaId, extension);
        }
        if (ownerType == MediaOwnerType.ROOM_TYPE) {
            return "hotels/%d/room-types/%d/thumbnail.%s".formatted(hotelId, ownerId, extension);
        }
        return kind == MediaKind.THUMBNAIL
                ? "hotels/%d/rooms/%d/thumbnail.%s".formatted(hotelId, ownerId, extension)
                : "hotels/%d/rooms/%d/panorama/%s.%s".formatted(hotelId, ownerId, mediaId, extension);
    }

    private String extensionOf(String key) {
        int dot = key.lastIndexOf('.');
        return dot == -1 ? "" : key.substring(dot + 1);
    }

    private void assertCanEdit(MediaOwnerType ownerType, Long ownerId, String roomPermission) throws Exception {
        if (ownerType == MediaOwnerType.HOTEL) {
            Hotel hotel = hotelRepository.findById(ownerId).orElseThrow(() -> new NotFound("Hotel not found"));
            if (!authorizeUtil.check_role_all("HOTEL_UPDATE_ALL")) {
                if (!authorizeUtil.check_role_all("HOTEL_UPDATE_OWN")) {
                    throw new Forbidden("You are not authorized to edit images of this hotel");
                }
                assertCallerBelongsToHotel(hotel.getId(), "You are not authorized to edit images of this hotel");
            }
        } else if (ownerType == MediaOwnerType.ROOM_TYPE) {
            RoomType roomType = roomTypeRepository.findById(ownerId).orElseThrow(() -> new NotFound("Room type not found"));
            if (!authorizeUtil.check_role_all(roomPermission)) {
                throw new Forbidden("You are not authorized to edit images of this room type");
            }
            if (!authorizeUtil.check_role_all("HOTEL_UPDATE_ALL")) {
                assertCallerBelongsToHotel(roomType.getHotel().getId(), "You are not authorized to edit images of this room type");
            }
        } else {
            Room room = roomRepository.findById(ownerId).orElseThrow(() -> new NotFound("Room not found"));
            if (!authorizeUtil.check_role_all(roomPermission)) {
                throw new Forbidden("You are not authorized to edit images of this room");
            }
            if (!authorizeUtil.check_role_all("HOTEL_UPDATE_ALL")) {
                assertCallerBelongsToHotel(room.getHotel().getId(), "You are not authorized to edit images of this room");
            }
        }
    }

    private static void assertKindAllowed(MediaOwnerType ownerType, MediaKind kind) throws ExceptMessage {
        if (ownerType == MediaOwnerType.ROOM_TYPE && kind != MediaKind.THUMBNAIL) {
            throw new ExceptMessage("Room type only supports THUMBNAIL media");
        }
    }

    private void assertCallerBelongsToHotel(Long hotelId, String message) throws Forbidden {
        Long userId = JwtUtils.getIdUserLogin();
        User caller = userRepository.getReferenceById(userId);
        if (caller.getHotel() == null || !caller.getHotel().getId().equals(hotelId)) {
            throw new Forbidden(message);
        }
    }
}
