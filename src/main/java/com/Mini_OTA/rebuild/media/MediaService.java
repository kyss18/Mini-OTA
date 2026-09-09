package com.Mini_OTA.rebuild.media;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.media.dto.ConfirmRequest;
import com.Mini_OTA.rebuild.media.dto.PresignRequest;
import com.Mini_OTA.rebuild.media.dto.PresignResponse;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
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
    private final UserRepository userRepository;
    private final AuthorizeUtil authorizeUtil;

    @Value("${r2.bucket}")
    private String bucket;

    @Value("${r2.public-base-url}")
    private String publicBaseUrl;

    // @Lazy trên chính 2 bean R2 (không phải trên toàn MediaService) — nếu
    // không, thiếu credential R2 (r2.access-key rỗng) sẽ làm SẬP TOÀN BỘ
    // backend ngay lúc khởi động (đã tự vấp lỗi này khi test: MediaService
    // là singleton, Spring eagerly tạo nó cùng lúc dựng context, kéo theo
    // R2Config.s3Presigner()/s3Client() cũng bị gọi ngay dù chưa ai upload
    // ảnh nào). Với @Lazy, Spring chỉ inject proxy, bean R2 thật chỉ được
    // dựng ở lần gọi presign/confirm/delete ĐẦU TIÊN — thiếu credential lúc
    // đó chỉ làm request đó lỗi 400, không kéo sập cả app.
    public MediaService(@Lazy S3Presigner s3Presigner, @Lazy S3Client s3Client, MediaAssetRepository mediaAssetRepository,
                         HotelRepository hotelRepository, RoomRepository roomRepository,
                         UserRepository userRepository, AuthorizeUtil authorizeUtil) {
        this.s3Presigner = s3Presigner;
        this.s3Client = s3Client;
        this.mediaAssetRepository = mediaAssetRepository;
        this.hotelRepository = hotelRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.authorizeUtil = authorizeUtil;
    }

    public PresignResponse presign(PresignRequest req) throws Exception {
        assertCanEdit(req.getOwnerType(), req.getOwnerId(), "ROOM_IMAGE_CREATE");

        String extension = EXTENSION_BY_CONTENT_TYPE.get(req.getContentType());
        if (extension == null) {
            throw new ExceptMessage("Unsupported content type: " + req.getContentType());
        }

        String mediaId = UUID.randomUUID().toString();
        String key = buildKey(req.getOwnerType(), req.getOwnerId(), mediaId, extension);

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
        assertCanEdit(req.getOwnerType(), req.getOwnerId(), "ROOM_IMAGE_CREATE");

        // key phải đúng tiền tố đã ký cho owner + mediaId này — chặn client
        // tự gán 1 key tuỳ ý (vd. ảnh của owner khác) vào record của mình.
        String expectedPrefix = "media/" + req.getOwnerType().name() + "/" + req.getOwnerId() + "/" + req.getMediaId();
        if (!req.getKey().startsWith(expectedPrefix)) {
            throw new ExceptMessage("Key không khớp với mediaId/owner đã presign");
        }

        MediaAsset asset = new MediaAsset();
        asset.setId(req.getMediaId());
        asset.setOwnerType(req.getOwnerType());
        asset.setOwnerId(req.getOwnerId());
        asset.setObjectKey(req.getKey());
        asset.setUrl(publicBaseUrl.replaceAll("/+$", "") + "/" + req.getKey());
        asset.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : nextSortOrder(req.getOwnerType(), req.getOwnerId()));
        return mediaAssetRepository.save(asset);
    }

    public List<MediaAsset> list(MediaOwnerType ownerType, Long ownerId) {
        return mediaAssetRepository.findByOwnerTypeAndOwnerIdOrderBySortOrderAsc(ownerType, ownerId);
    }

    public void delete(String mediaId) throws Exception {
        MediaAsset asset = mediaAssetRepository.findById(mediaId)
                .orElseThrow(() -> new NotFound("Media not found"));
        assertCanEdit(asset.getOwnerType(), asset.getOwnerId(), "ROOM_IMAGE_DELETE");

        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(asset.getObjectKey())
                .build());
        mediaAssetRepository.delete(asset);
    }

    private int nextSortOrder(MediaOwnerType ownerType, Long ownerId) {
        return mediaAssetRepository.findByOwnerTypeAndOwnerIdOrderBySortOrderAsc(ownerType, ownerId).size();
    }

    private String buildKey(MediaOwnerType ownerType, Long ownerId, String mediaId, String extension) {
        return "media/" + ownerType.name() + "/" + ownerId + "/" + mediaId + "." + extension;
    }

    // Quyền sửa ảnh đi theo ĐÚNG quy tắc hiện có của Hotel/Room, không tự bịa
    // permission mới:
    //  - Hotel: HOTEL_UPDATE_ALL, hoặc HOTEL_UPDATE_OWN + đúng hotel của
    //    caller — giống hệt HotelService.update_hotel/delete_hotel.
    //  - Room: chỉ cần đúng permission ROOM_IMAGE_CREATE/ROOM_IMAGE_DELETE,
    //    giống RoomImageController hiện tại. Lưu ý: permission này hiện
    //    KHÔNG scope theo hotel sở hữu room (khoảng hở đã có sẵn ở
    //    RoomImageService từ trước) — module media giữ nguyên hành vi cũ,
    //    không mở rộng thêm lỗ hổng nào mới, cũng không tự ý siết chặt hơn.
    private void assertCanEdit(MediaOwnerType ownerType, Long ownerId, String roomPermission) throws Exception {
        if (ownerType == MediaOwnerType.HOTEL) {
            Hotel hotel = hotelRepository.findById(ownerId).orElseThrow(() -> new NotFound("Hotel not found"));
            if (!authorizeUtil.check_role_all("HOTEL_UPDATE_ALL")) {
                if (!authorizeUtil.check_role_all("HOTEL_UPDATE_OWN")) {
                    throw new Forbidden("You are not authorized to edit images of this hotel");
                }
                Long userId = JwtUtils.getIdUserLogin();
                User caller = userRepository.getReferenceById(userId);
                if (caller.getHotel() == null || !caller.getHotel().getId().equals(hotel.getId())) {
                    throw new Forbidden("You are not authorized to edit images of this hotel");
                }
            }
        } else {
            roomRepository.findById(ownerId).orElseThrow(() -> new NotFound("Room not found"));
            if (!authorizeUtil.check_role_all(roomPermission)) {
                throw new Forbidden("You are not authorized to edit images of this room");
            }
        }
    }
}
