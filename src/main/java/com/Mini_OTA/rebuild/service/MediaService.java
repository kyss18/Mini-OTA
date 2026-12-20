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

// Cây thư mục thật trên R2 (Hotel: 1 thumbnail + các ảnh 360 cấp hotel như
// hành lang/sảnh; Room: 1 thumbnail + nhiều ảnh panorama 360):
//   hotels/{hotelId}/thumbnail.{ext}
//   hotels/{hotelId}/panorama/{mediaId}.{ext}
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

    // @Lazy trên chính 2 bean R2 (không phải trên toàn MediaService) — nếu
    // không, thiếu credential R2 (r2.access-key rỗng) sẽ làm SẬP TOÀN BỘ
    // backend ngay lúc khởi động (đã tự vấp lỗi này khi test: MediaService
    // là singleton, Spring eagerly tạo nó cùng lúc dựng context, kéo theo
    // R2Config.s3Presigner()/s3Client() cũng bị gọi ngay dù chưa ai upload
    // ảnh nào). Với @Lazy, Spring chỉ inject proxy, bean R2 thật chỉ được
    // dựng ở lần gọi presign/confirm/delete ĐẦU TIÊN — thiếu credential lúc
    // đó chỉ làm request đó lỗi 400, không kéo sập cả app.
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
            replaceExistingThumbnail(req.getOwnerType(), req.getOwnerId(), req.getKey());
        }

        MediaAsset asset = new MediaAsset();
        asset.setId(req.getMediaId());
        asset.setOwnerType(req.getOwnerType());
        asset.setOwnerId(req.getOwnerId());
        asset.setKind(req.getKind());
        asset.setObjectKey(req.getKey());
        // Key thumbnail cố định nên ảnh mới có CÙNG URL với ảnh cũ — R2 không
        // gửi Cache-Control, trình duyệt/<img> giữ nguyên src và tiếp tục hiện
        // ảnh cũ dù object đã được thay. Gắn ?v=<thời điểm> để mỗi lần đổi ảnh
        // ra một URL mới (R2 bỏ qua query). Panorama key đã chứa mediaId nên
        // không cần.
        String baseUrl = publicBaseUrl.replaceAll("/+$", "") + "/" + req.getKey();
        asset.setUrl(req.getKind() == MediaKind.THUMBNAIL ? baseUrl + "?v=" + System.currentTimeMillis() : baseUrl);
        asset.setSortOrder(req.getKind() == MediaKind.PANORAMA ? nextPanoramaSortOrder(req.getOwnerType(), req.getOwnerId()) : 0);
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
        } else {
            // Báo cho ai quan tâm (module tour tự sinh scene cho panorama mới).
            eventPublisher.publishEvent(new PanoramaConfirmedEvent(saved.getId()));
        }
        return saved;
    }

    public List<MediaAsset> list(MediaOwnerType ownerType, Long ownerId, MediaKind kind) {
        return kind == null
                ? mediaAssetRepository.findByOwnerTypeAndOwnerIdOrderBySortOrderAsc(ownerType, ownerId)
                : mediaAssetRepository.findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(ownerType, ownerId, kind);
    }

    // cascade = false (mặc định): nếu module khác báo ảnh này đang được dùng (vd.
    // hotspot của panorama khác trỏ tới nó — xem MediaDeleteHook) thì CHẶN bằng
    // 409 kèm danh sách để người dùng xác nhận. cascade = true: xoá luôn; các
    // khoá ngoại ON DELETE CASCADE ở DB dọn đúng phần phụ thuộc.
    //
    // Thứ tự: xoá DB trước (trong transaction), file R2 xoá SAU khi commit và
    // chỉ best-effort — trước đây xoá R2 trước nên nếu DB lỗi thì mất file mà
    // dòng DB vẫn còn (ảnh 404).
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
        // Xoá hẳn (không phải thay thế bằng ảnh mới) thì dọn luôn field cũ,
        // tránh để lại URL R2 đã chết (404) — xem writeBackLegacyThumbnail.
        if (asset.getKind() == MediaKind.THUMBNAIL) {
            writeBackLegacyThumbnail(asset.getOwnerType(), asset.getOwnerId(), "");
        }
        deleteObjectAfterCommit(asset.getObjectKey());
    }

    // Phụ thuộc từ BÊN NGOÀI vào ảnh của một chủ sắp bị xoá hẳn (vd. hotspot ở hành
    // lang trỏ vào panorama của phòng sắp xoá) — để hỏi người dùng trước khi xoá
    // phòng. Rỗng = xoá thoải mái.
    public List<String> findOwnerBlockers(MediaOwnerType ownerType, Long ownerId) {
        return deleteHooks.stream().flatMap(h -> h.findOwnerBlockers(ownerType, ownerId).stream()).toList();
    }

    // Xoá TOÀN BỘ ảnh (thumbnail + panorama) của một chủ sắp bị xoá: phòng hoặc khách
    // sạn. Bảng media_assets cố ý không có khoá ngoại tới hotels/rooms (xem
    // MediaAsset) nên nếu không gọi hàm này lúc xoá chủ thì dòng ảnh + file R2 ở lại
    // mồ côi mãi mãi.
    //
    // Gọi TRONG transaction xoá chủ (RoomService/HotelService): lỗi ở bước nào cũng
    // rollback cả hai, còn file R2 chỉ bị xoá SAU khi commit nên rollback không làm
    // mất file. Không kiểm quyền sửa ảnh — người gọi đã được kiểm quyền xoá chủ.
    // Scene/hotspot của tour đi theo bằng khoá ngoại ON DELETE CASCADE; không có
    // onDeleted vì cả phạm vi của chủ biến mất; không dọn Hotel.image/Room.thumbnail
    // vì chính chủ cũng sắp bị xoá.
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

    // Ảnh MỒ CÔI: chủ (hotel/room) đã bị xoá nhưng dòng media + file R2 còn lại — hậu
    // quả của các lần xoá TRƯỚC KHI có deleteAllOfOwner (kể cả seed dữ liệu test xoá
    // hàng loạt hotel). findOrphans chỉ liệt kê; purgeOrphans mới xoá thật.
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

    // Backfill 1 lần (idempotent, tự bỏ qua phần đã khớp) — đồng bộ lại TOÀN
    // BỘ Hotel.image/RoomType.thumbnail theo đúng ảnh THUMBNAIL đang có trong
    // media_assets. Cần cho dữ liệu đã confirm TRƯỚC KHI có bước ghi ngược ở
    // confirm()/delete() (vd. đợt migrate hàng loạt ảnh picsum lên R2) — gọi
    // từ StartupRunner mỗi lần khởi động, rất rẻ sau lần đầu vì hầu hết đã
    // khớp sẵn.
    public void syncLegacyThumbnailsFromMediaAssets() {
        for (MediaAsset asset : mediaAssetRepository.findByKind(MediaKind.THUMBNAIL)) {
            // Room không còn field thumbnail (đã chuyển sang RoomType) -> ảnh
            // THUMBNAIL owner ROOM cũ không có gì để đồng bộ.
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

    // Đồng bộ field đọc nhanh Hotel.image/RoomType.thumbnail theo đúng ảnh
    // THUMBNAIL hiện có trong media_assets — gọi lại từ MediaService.confirm/
    // delete, và từ syncLegacyThumbnailsFromMediaAssets ở trên.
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
        // ROOM: Room không còn thumbnail -> không ghi ngược gì.
    }

    // THUMBNAIL luôn đúng 1 ảnh/owner — upload mới thì dọn sạch ảnh cũ (DB +
    // R2) trước khi lưu ảnh mới. Không dùng UPDATE tại chỗ vì object key có
    // thể đổi (khác extension giữa 2 lần upload).
    //
    // Key thumbnail cố định (không chứa mediaId) nên upload lại cùng extension
    // cho ra ĐÚNG key cũ: browser đã PUT ghi đè object đó rồi, xoá object ở
    // đây sẽ xoá luôn ảnh MỚI (DB trỏ tới file không còn — ảnh 404). Trường
    // hợp trùng key chỉ xoá dòng DB cũ, giữ nguyên object.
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

    // Xoá object R2 SAU khi transaction hiện tại commit (nếu không có transaction
    // thì xoá ngay). Lỗi R2 chỉ log — dòng DB đã xoá nên tệ nhất là 1 file mồ côi
    // trên R2 (dọn được), tốt hơn nhiều so với dòng DB trỏ tới file đã mất.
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

    // Xoá nhiều object bằng DeleteObjects (tối đa 1000 key/lần) thay vì từng object —
    // xoá cả khách sạn hay dọn hàng trăm ảnh mồ côi sẽ không phải chờ hàng trăm lượt gọi
    // R2 nối đuôi nhau. Cùng nguyên tắc: sau commit, chỉ log lỗi; nếu lệnh hàng loạt
    // hỏng hẳn thì lùi về xoá từng object.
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

    // HOTEL: ownerId CHÍNH LÀ hotelId. ROOM / ROOM_TYPE: phải tra entity để lấy
    // hotel cha (dùng cho cây thư mục hotels/{hotelId}/rooms|room-types/{id}/...).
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
            // Panorama cấp hotel (hành lang, sảnh...) — key có mediaId vì
            // hotel có thể có nhiều scene 360°, khác thumbnail (đúng 1 ảnh).
            return kind == MediaKind.THUMBNAIL
                    ? "hotels/%d/thumbnail.%s".formatted(hotelId, extension)
                    : "hotels/%d/panorama/%s.%s".formatted(hotelId, mediaId, extension);
        }
        if (ownerType == MediaOwnerType.ROOM_TYPE) {
            // Chỉ có thumbnail (assertKindAllowed chặn panorama).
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

    // Quyền sửa ảnh đi theo ĐÚNG quy tắc hiện có của Hotel/Room, không tự bịa
    // permission mới:
    //  - Hotel: HOTEL_UPDATE_ALL, hoặc HOTEL_UPDATE_OWN + đúng hotel của
    //    caller — giống hệt HotelService.update_hotel/delete_hotel.
    //  - Room: cần đúng permission ROOM_IMAGE_CREATE/ROOM_IMAGE_DELETE (áp
    //    dụng cho cả thumbnail lẫn panorama của room) VÀ — trừ người có
    //    HOTEL_UPDATE_ALL — room đó phải thuộc đúng hotel của caller. Trước
    //    đây chỉ kiểm permission nên owner hotel A xin presign được ảnh cho
    //    room của hotel B (đã tự tái hiện: owner hotel 2 presign được
    //    hotels/1/rooms/1/...).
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
            // Cùng quy tắc với ảnh phòng: permission ROOM_IMAGE_* + đúng hotel của caller.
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

    // ROOM_TYPE chỉ có thumbnail; tour 360° (panorama) vẫn gắn theo phòng vật
    // lý hoặc hotel — TourService coi mọi owner khác HOTEL là ROOM.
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
