package com.Mini_OTA.rebuild.media;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Room;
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

// Cây thư mục thật trên R2 (khớp UI: Hotel chỉ 1 thumbnail; Room có 1
// thumbnail + nhiều ảnh panorama 360):
//   hotels/{hotelId}/thumbnail.{ext}
//   hotels/{hotelId}/rooms/{roomId}/thumbnail.{ext}
//   hotels/{hotelId}/rooms/{roomId}/panorama/{mediaId}.{ext}
// THUMBNAIL dùng tên file CỐ ĐỊNH (không nhúng mediaId) — upload mới ghi đè
// đúng object cũ trên R2 (PUT cùng key), kèm xoá row DB + object R2 CŨ nếu
// khác extension (vd. đổi từ .jpg sang .png thì key khác nhau, object .jpg
// cũ sẽ mồ côi nếu không xoá tay — xem replaceExistingThumbnail).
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
        validateKind(req.getOwnerType(), req.getKind());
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
        validateKind(req.getOwnerType(), req.getKind());
        assertCanEdit(req.getOwnerType(), req.getOwnerId(), "ROOM_IMAGE_CREATE");

        // Tự build lại ĐÚNG key kỳ vọng từ (ownerType, ownerId, kind, mediaId,
        // extension lấy từ chính key client gửi) rồi so khớp CHÍNH XÁC với key
        // client trả về — chặn client tự gán key tuỳ ý (vd. ảnh của owner
        // khác) vào record của mình. Với THUMBNAIL, key không chứa mediaId
        // (tên cố định) nên không thể so theo prefix như PANORAMA được nữa.
        long hotelId = resolveHotelId(req.getOwnerType(), req.getOwnerId());
        String extension = extensionOf(req.getKey());
        String expectedKey = buildKey(req.getOwnerType(), req.getOwnerId(), req.getKind(), hotelId, req.getMediaId(), extension);
        if (!expectedKey.equals(req.getKey())) {
            throw new ExceptMessage("Key không khớp với owner/kind đã presign");
        }

        if (req.getKind() == MediaKind.THUMBNAIL) {
            replaceExistingThumbnail(req.getOwnerType(), req.getOwnerId());
        }

        MediaAsset asset = new MediaAsset();
        asset.setId(req.getMediaId());
        asset.setOwnerType(req.getOwnerType());
        asset.setOwnerId(req.getOwnerId());
        asset.setKind(req.getKind());
        asset.setObjectKey(req.getKey());
        asset.setUrl(publicBaseUrl.replaceAll("/+$", "") + "/" + req.getKey());
        asset.setSortOrder(req.getKind() == MediaKind.PANORAMA ? nextPanoramaSortOrder(req.getOwnerId()) : 0);
        MediaAsset saved = mediaAssetRepository.save(asset);

        // Ghi thẳng URL mới vào Hotel.image/Room.thumbnail — bug thật đã tự
        // vấp: GET /hotels (list) và /map đọc THẲNG field này (không qua
        // media_assets), nên nếu chỉ lưu ở media_assets thì list/map vẫn hiện
        // ảnh cũ trong khi trang chi tiết (đọc riêng qua media) lại đúng, gây
        // lệch dữ liệu giữa các màn hình. media_assets vẫn là nguồn sự thật
        // (phục vụ xoá/thay thế/panorama), field cũ chỉ là bản sao đọc nhanh
        // cho các endpoint sẵn có.
        if (req.getKind() == MediaKind.THUMBNAIL) {
            writeBackLegacyThumbnail(req.getOwnerType(), req.getOwnerId(), saved.getUrl());
        }
        return saved;
    }

    public List<MediaAsset> list(MediaOwnerType ownerType, Long ownerId, MediaKind kind) {
        return kind == null
                ? mediaAssetRepository.findByOwnerTypeAndOwnerIdOrderBySortOrderAsc(ownerType, ownerId)
                : mediaAssetRepository.findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(ownerType, ownerId, kind);
    }

    public void delete(String mediaId) throws Exception {
        MediaAsset asset = mediaAssetRepository.findById(mediaId)
                .orElseThrow(() -> new NotFound("Media not found"));
        assertCanEdit(asset.getOwnerType(), asset.getOwnerId(), "ROOM_IMAGE_DELETE");
        deleteAssetAndObject(asset);
        // Xoá hẳn (không phải thay thế bằng ảnh mới) thì dọn luôn field cũ,
        // tránh để lại URL R2 đã chết (404) — xem writeBackLegacyThumbnail.
        if (asset.getKind() == MediaKind.THUMBNAIL) {
            writeBackLegacyThumbnail(asset.getOwnerType(), asset.getOwnerId(), "");
        }
    }

    // Backfill 1 lần (idempotent, tự bỏ qua phần đã khớp) — đồng bộ lại TOÀN
    // BỘ Hotel.image/Room.thumbnail theo đúng ảnh THUMBNAIL đang có trong
    // media_assets. Cần cho dữ liệu đã confirm TRƯỚC KHI có bước ghi ngược ở
    // confirm()/delete() (vd. đợt migrate hàng loạt ảnh picsum lên R2) — gọi
    // từ StartupRunner mỗi lần khởi động, rất rẻ sau lần đầu vì hầu hết đã
    // khớp sẵn.
    public void syncLegacyThumbnailsFromMediaAssets() {
        for (MediaAsset asset : mediaAssetRepository.findByKind(MediaKind.THUMBNAIL)) {
            boolean alreadySynced = asset.getOwnerType() == MediaOwnerType.HOTEL
                    ? hotelRepository.findById(asset.getOwnerId()).map(h -> asset.getUrl().equals(h.getImage())).orElse(true)
                    : roomRepository.findById(asset.getOwnerId()).map(r -> asset.getUrl().equals(r.getThumbnail())).orElse(true);
            if (!alreadySynced) {
                writeBackLegacyThumbnail(asset.getOwnerType(), asset.getOwnerId(), asset.getUrl());
            }
        }
    }

    // Đồng bộ field đọc nhanh Hotel.image/Room.thumbnail theo đúng ảnh
    // THUMBNAIL hiện có trong media_assets — gọi lại từ MediaService.confirm/
    // delete, và từ syncLegacyThumbnailsFromMediaAssets ở trên.
    private void writeBackLegacyThumbnail(MediaOwnerType ownerType, Long ownerId, String url) {
        if (ownerType == MediaOwnerType.HOTEL) {
            hotelRepository.findById(ownerId).ifPresent(h -> {
                h.setImage(url);
                hotelRepository.save(h);
            });
        } else {
            roomRepository.findById(ownerId).ifPresent(r -> {
                r.setThumbnail(url);
                roomRepository.save(r);
            });
        }
    }

    // THUMBNAIL luôn đúng 1 ảnh/owner — upload mới thì dọn sạch ảnh cũ (DB +
    // R2) trước khi lưu ảnh mới. Không dùng UPDATE tại chỗ vì object key có
    // thể đổi (khác extension giữa 2 lần upload).
    private void replaceExistingThumbnail(MediaOwnerType ownerType, Long ownerId) {
        for (MediaAsset old : mediaAssetRepository.findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(ownerType, ownerId, MediaKind.THUMBNAIL)) {
            deleteAssetAndObject(old);
        }
    }

    private void deleteAssetAndObject(MediaAsset asset) {
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(asset.getObjectKey())
                .build());
        mediaAssetRepository.delete(asset);
    }

    private int nextPanoramaSortOrder(Long roomId) {
        return mediaAssetRepository
                .findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(MediaOwnerType.ROOM, roomId, MediaKind.PANORAMA)
                .size();
    }

    // Hotel chỉ hỗ trợ THUMBNAIL (đúng yêu cầu: hotel chỉ có 1 ảnh) — PANORAMA
    // chỉ có ở Room.
    private void validateKind(MediaOwnerType ownerType, MediaKind kind) throws ExceptMessage {
        if (ownerType == MediaOwnerType.HOTEL && kind != MediaKind.THUMBNAIL) {
            throw new ExceptMessage("Hotel chỉ hỗ trợ ảnh thumbnail");
        }
    }

    // HOTEL: ownerId CHÍNH LÀ hotelId. ROOM: phải tra Room để lấy hotel cha
    // (dùng cho cây thư mục hotels/{hotelId}/rooms/{roomId}/...).
    private long resolveHotelId(MediaOwnerType ownerType, Long ownerId) throws NotFound {
        if (ownerType == MediaOwnerType.HOTEL) {
            return ownerId;
        }
        Room room = roomRepository.findById(ownerId).orElseThrow(() -> new NotFound("Room not found"));
        return room.getHotel().getId();
    }

    private String buildKey(MediaOwnerType ownerType, Long ownerId, MediaKind kind, long hotelId, String mediaId, String extension) {
        if (ownerType == MediaOwnerType.HOTEL) {
            return "hotels/%d/thumbnail.%s".formatted(hotelId, extension);
        }
        return kind == MediaKind.THUMBNAIL
                ? "hotels/%d/rooms/%d/thumbnail.%s".formatted(hotelId, ownerId, extension)
                : "hotels/%d/rooms/%d/panorama/%s.%s".formatted(hotelId, ownerId, mediaId, extension);
    }

    private String extensionOf(String key) {
        int dot = key.lastIndexOf('.');
        return dot == -1 ? "" : key.substring(dot + 1);
    }

    // Quyền sửa ảnh đi theo ĐÚNG quy tắc hiện có của Hotel/Room, không tự bịa
    // permission mới:
    //  - Hotel: HOTEL_UPDATE_ALL, hoặc HOTEL_UPDATE_OWN + đúng hotel của
    //    caller — giống hệt HotelService.update_hotel/delete_hotel.
    //  - Room: chỉ cần đúng permission ROOM_IMAGE_CREATE/ROOM_IMAGE_DELETE,
    //    giống RoomImageController hiện tại (áp dụng cho cả thumbnail lẫn
    //    panorama của room). Lưu ý: permission này hiện KHÔNG scope theo
    //    hotel sở hữu room (khoảng hở đã có sẵn ở RoomImageService từ
    //    trước) — module media giữ nguyên hành vi cũ, không mở rộng thêm lỗ
    //    hổng nào mới, cũng không tự ý siết chặt hơn.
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
