package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Forbidden;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.PanoramaHotspot;
import com.Mini_OTA.rebuild.domain.PanoramaScene;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Tour.SaveHotspotsRequest;
import com.Mini_OTA.rebuild.domain.request.Tour.UpdateSceneRequest;
import com.Mini_OTA.rebuild.domain.response.Tour.TourResponse;
import com.Mini_OTA.rebuild.domain.response.Tour.TourResponse.HotspotDto;
import com.Mini_OTA.rebuild.domain.response.Tour.TourResponse.SceneDto;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.MediaAssetRepository;
import com.Mini_OTA.rebuild.repository.PanoramaHotspotRepository;
import com.Mini_OTA.rebuild.repository.PanoramaSceneRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.HotspotType;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

// Đồ thị tour 360° của 1 hotel. NGUỒN SỰ THẬT của "có những panorama nào, thuộc
// đâu" là module media (ảnh PANORAMA + chủ sở hữu hotel/room, upload ở trang
// quản lý hotel/room). Mỗi ảnh PANORAMA có đúng 1 PanoramaScene = metadata phía
// tour (tên vi/en, cờ điểm bắt đầu) + đầu mút cho hotspot; scene được TỰ SINH
// (xem provisionForMedia/ensureScenes) và phạm vi của nó luôn khớp chủ ảnh —
// không tạo/chuyển/xoá scene bằng tay nữa. Xoá panorama xử lý ở module media
// (MediaService.delete + TourMediaDeleteHook).
@Service
public class TourService {
    private static final Logger log = LoggerFactory.getLogger(TourService.class);
    private static final int MAX_HOTSPOTS_PER_SCENE = 50;

    private final PanoramaSceneRepository sceneRepository;
    private final PanoramaHotspotRepository hotspotRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final AuthorizeUtil authorizeUtil;

    public TourService(PanoramaSceneRepository sceneRepository, PanoramaHotspotRepository hotspotRepository,
                       MediaAssetRepository mediaAssetRepository, HotelRepository hotelRepository,
                       RoomRepository roomRepository, UserRepository userRepository, AuthorizeUtil authorizeUtil) {
        this.sceneRepository = sceneRepository;
        this.hotspotRepository = hotspotRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.hotelRepository = hotelRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.authorizeUtil = authorizeUtil;
    }

    // ---------- đọc (public) ----------

    // roomId == null: xem từ gốc (thumbnail hotel) -> bắt đầu ở scene entry cấp
    // hotel. roomId != null: xem trực tiếp 1 phòng -> bắt đầu ở scene entry của
    // phòng đó. Cả 2 trường hợp đều trả CẢ đồ thị hotel để đi tiếp qua hotspot.
    @Transactional(readOnly = true)
    public TourResponse getTour(Long hotelId, Long roomId) {
        return buildTour(hotelId, roomId);
    }

    private TourResponse buildTour(Long hotelId, Long roomId) {
        hotelRepository.findById(hotelId).orElseThrow(() -> new NotFound("Hotel not found"));
        List<PanoramaScene> scenes = sceneRepository.findTourScenes(hotelId);
        Map<String, List<HotspotDto>> hotspotsByScene = loadHotspots(scenes);

        List<SceneDto> sceneDtos = scenes.stream()
                .map(s -> toDto(s, hotspotsByScene.getOrDefault(s.getId(), List.of())))
                .toList();
        return new TourResponse(hotelId, resolveStartSceneId(scenes, roomId), sceneDtos);
    }

    private String resolveStartSceneId(List<PanoramaScene> scenes, Long roomId) {
        if (scenes.isEmpty()) return null;
        if (roomId != null) {
            List<PanoramaScene> roomScenes = scenes.stream()
                    .filter(s -> s.getRoom() != null && roomId.equals(s.getRoom().getId()))
                    .toList();
            if (!roomScenes.isEmpty()) {
                return roomScenes.stream().filter(PanoramaScene::isEntry).findFirst().orElse(roomScenes.get(0)).getId();
            }
        }
        return scenes.stream()
                .filter(s -> s.getRoom() == null && s.isEntry())
                .findFirst()
                .orElse(scenes.get(0))
                .getId();
    }

    // ---------- editor (cần quyền sửa hotel) ----------

    // Mở editor: bảo đảm MỌI ảnh PANORAMA của hotel (cấp hotel + các phòng) đều có
    // scene (ảnh upload từ trước, hoặc sự kiện tự sinh bị lỗi) rồi trả tour.
    @Transactional
    public TourResponse syncTour(Long hotelId) throws Exception {
        Hotel hotel = hotelRepository.findById(hotelId).orElseThrow(() -> new NotFound("Hotel not found"));
        assertCanEditHotel(hotel);
        ensureScenes(hotel);
        return buildTour(hotelId, null);
    }

    // Đổi tên vi/en và/hoặc đặt làm scene bắt đầu của phạm vi. Phạm vi KHÔNG đổi
    // được ở đây — nó do nơi upload ảnh quyết định.
    @Transactional
    public SceneDto updateScene(String sceneId, UpdateSceneRequest req) throws Exception {
        PanoramaScene scene = findScene(sceneId);
        assertCanEditHotel(scene.getHotel());

        scene.setNameVi(req.nameVi().trim());
        scene.setNameEn(blankToNull(req.nameEn()));
        if (req.sortOrder() != null) scene.setSortOrder(req.sortOrder());
        if (Boolean.TRUE.equals(req.entry()) && !scene.isEntry()) {
            clearEntry(scopeScenes(scene.getHotel().getId(), scene.getRoom()));
            scene.setEntry(true);
        }
        sceneRepository.save(scene);
        return toDto(scene, loadHotspots(List.of(scene)).getOrDefault(scene.getId(), List.of()));
    }

    // Ghi ĐÈ toàn bộ hotspot của 1 scene. rollbackFor=Exception: 1 hotspot sai
    // (kể cả lỗi FK lúc flush) thì giữ nguyên danh sách cũ, không ghi dở.
    @Transactional(rollbackFor = Exception.class)
    public List<HotspotDto> saveHotspots(String sceneId, SaveHotspotsRequest req) throws Exception {
        PanoramaScene scene = findScene(sceneId);
        assertCanEditHotel(scene.getHotel());

        List<SaveHotspotsRequest.HotspotInput> inputs = req.hotspots();
        if (inputs.size() > MAX_HOTSPOTS_PER_SCENE) {
            throw new ExceptMessage("Tối đa " + MAX_HOTSPOTS_PER_SCENE + " hotspot mỗi panorama");
        }

        // Kiểm hết trước khi xoá gì — sai 1 hotspot thì giữ nguyên danh sách cũ.
        Map<String, PanoramaScene> targets = new LinkedHashMap<>();
        for (SaveHotspotsRequest.HotspotInput in : inputs) {
            if (in.pitch() < -90 || in.pitch() > 90) {
                throw new ExceptMessage("pitch phải trong khoảng −90 đến 90 độ");
            }
            if (in.type() == HotspotType.NAVIGATION) {
                if (in.targetSceneId() == null || in.targetSceneId().isBlank()) {
                    throw new ExceptMessage("Hotspot chuyển cảnh cần chọn panorama đích");
                }
                if (in.targetSceneId().equals(sceneId)) {
                    throw new ExceptMessage("Hotspot không được trỏ về chính panorama chứa nó");
                }
                PanoramaScene target = targets.computeIfAbsent(in.targetSceneId(), this::findTargetScene);
                assertLinkAllowed(scene, target);
            }
        }

        hotspotRepository.deleteAllByScene(sceneId);
        List<HotspotDto> saved = new ArrayList<>();
        int order = 0;
        for (SaveHotspotsRequest.HotspotInput in : inputs) {
            PanoramaHotspot h = new PanoramaHotspot();
            h.setId(UUID.randomUUID().toString());
            h.setScene(scene);
            h.setType(in.type());
            h.setYaw(normalizeYaw(in.yaw()));
            h.setPitch(in.pitch());
            h.setNameVi(in.nameVi().trim());
            h.setNameEn(blankToNull(in.nameEn()));
            if (in.type() == HotspotType.INFO) {
                h.setDescriptionVi(blankToNull(in.descriptionVi()));
                h.setDescriptionEn(blankToNull(in.descriptionEn()));
            } else {
                h.setTargetScene(targets.get(in.targetSceneId()));
            }
            h.setSortOrder(order++);
            hotspotRepository.save(h);
            saved.add(toDto(h));
        }
        try {
            hotspotRepository.flush();
        } catch (DataIntegrityViolationException e) {
            // Panorama đích vừa bị xoá ở tab/người khác giữa lúc kiểm và lúc ghi.
            throw new ExceptMessage("Panorama đích vừa bị xoá hoặc không còn hợp lệ, hãy tải lại trang");
        }
        return saved;
    }

    // Luật liên kết:
    //  - cùng hotel;
    //  - panorama CẤP HOTEL (hành lang, sảnh) -> tới panorama cấp hotel hoặc của
    //    BẤT KỲ phòng nào (hành lang phải dẫn được vào phòng);
    //  - panorama của PHÒNG R -> chỉ tới panorama cấp hotel hoặc của chính phòng R
    //    (muốn sang phòng khác phải quay ra hành lang).
    private void assertLinkAllowed(PanoramaScene source, PanoramaScene target) throws ExceptMessage {
        if (!source.getHotel().getId().equals(target.getHotel().getId())) {
            throw new ExceptMessage("Panorama đích phải thuộc cùng khách sạn");
        }
        if (source.getRoom() == null) return;
        boolean targetIsHotelLevel = target.getRoom() == null;
        boolean sameRoom = target.getRoom() != null && target.getRoom().getId().equals(source.getRoom().getId());
        if (!targetIsHotelLevel && !sameRoom) {
            throw new ExceptMessage("Panorama của «" + Room.displayName(source.getRoom())
                    + "» chỉ được liên kết tới panorama của chính phòng đó hoặc của khách sạn");
        }
    }

    // ---------- tự sinh scene cho panorama ----------

    // Gọi khi 1 ảnh PANORAMA vừa được confirm (xem TourProvisioner). Transaction
    // riêng để lỗi ở đây không kéo hỏng việc upload — thiếu sót sẽ được ensureScenes bù.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void provisionForMedia(String mediaId) {
        MediaAsset media = mediaAssetRepository.findById(mediaId).orElse(null);
        if (media == null || media.getKind() != MediaKind.PANORAMA || sceneRepository.existsByMedia_Id(mediaId)) return;

        Hotel hotel;
        Room room = null;
        if (media.getOwnerType() == MediaOwnerType.HOTEL) {
            hotel = hotelRepository.findById(media.getOwnerId()).orElse(null);
        } else {
            room = roomRepository.findById(media.getOwnerId()).orElse(null);
            hotel = room == null ? null : room.getHotel();
        }
        if (hotel == null) return;
        createSceneFor(media, hotel, room);
    }

    // Backfill toàn hệ thống lúc khởi động: ảnh PANORAMA upload TRƯỚC khi có cơ
    // chế tự sinh vẫn có scene. Idempotent, rẻ khi mọi thứ đã khớp.
    @Transactional
    public void ensureAllScenes() {
        Set<Long> hotelIds = new LinkedHashSet<>();
        for (MediaAsset m : mediaAssetRepository.findByKind(MediaKind.PANORAMA)) {
            if (m.getOwnerType() == MediaOwnerType.HOTEL) {
                hotelIds.add(m.getOwnerId());
            } else {
                roomRepository.findById(m.getOwnerId()).ifPresent(r -> hotelIds.add(r.getHotel().getId()));
            }
        }
        for (Long hotelId : hotelIds) {
            hotelRepository.findById(hotelId).ifPresent(this::ensureScenes);
        }
    }

    // Bảo đảm mỗi ảnh PANORAMA của hotel có scene, scene khớp chủ ảnh, và mỗi
    // phạm vi có đúng 1 scene bắt đầu.
    private void ensureScenes(Hotel hotel) {
        Long hotelId = hotel.getId();
        List<Room> rooms = roomRepository.findByHotel_Id(hotelId);
        Map<Long, Room> roomById = rooms.stream().collect(Collectors.toMap(Room::getId, r -> r));

        List<MediaAsset> panoramas = new ArrayList<>(mediaAssetRepository
                .findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(MediaOwnerType.HOTEL, hotelId, MediaKind.PANORAMA));
        if (!rooms.isEmpty()) {
            panoramas.addAll(mediaAssetRepository.findByKindAndOwnerTypeAndOwnerIdInOrderBySortOrderAsc(
                    MediaKind.PANORAMA, MediaOwnerType.ROOM, new ArrayList<>(roomById.keySet())));
        }

        Map<String, PanoramaScene> byMediaId = sceneRepository.findTourScenes(hotelId).stream()
                .collect(Collectors.toMap(s -> s.getMedia().getId(), s -> s));

        for (MediaAsset m : panoramas) {
            Room room = m.getOwnerType() == MediaOwnerType.ROOM ? roomById.get(m.getOwnerId()) : null;
            PanoramaScene scene = byMediaId.get(m.getId());
            if (scene == null) {
                createSceneFor(m, hotel, room);
            } else if (Objects.equals(idOf(scene.getRoom()), idOf(room))) {
                // Scene có từ trước khi có room_type_id, hoặc phòng đã đổi loại.
                RoomType roomType = roomTypeOf(room);
                if (!Objects.equals(idOf(scene.getRoomType()), idOf(roomType))) {
                    scene.setRoomType(roomType);
                    sceneRepository.save(scene);
                }
            } else {
                log.warn("Panorama {} lệch phạm vi (scene: {}, chủ ảnh: {}) — sửa theo chủ ảnh",
                        m.getId(), idOf(scene.getRoom()), idOf(room));
                scene.setRoom(room);
                scene.setRoomType(roomTypeOf(room));
                sceneRepository.save(scene);
            }
        }

        normalizeScope(hotelId, null);
        for (Room room : rooms) normalizeScope(hotelId, room);
    }

    private void createSceneFor(MediaAsset media, Hotel hotel, Room room) {
        List<PanoramaScene> scope = scopeScenes(hotel.getId(), room);
        String defaultName = "Panorama " + (scope.size() + 1);

        PanoramaScene scene = new PanoramaScene();
        scene.setId(UUID.randomUUID().toString());
        scene.setMedia(media);
        scene.setHotel(hotel);
        scene.setRoom(room);
        scene.setRoomType(roomTypeOf(room));
        scene.setNameVi(defaultName);
        scene.setNameEn(defaultName);
        scene.setEntry(scope.isEmpty());
        scene.setSortOrder(media.getSortOrder());
        sceneRepository.save(scene);
    }

    // Gọi từ TourMediaDeleteHook sau khi 1 panorama bị xoá: nếu nó là scene bắt đầu
    // của phạm vi thì đẩy scene còn lại đầu tiên lên, phạm vi không bị mất điểm vào.
    @Transactional
    public void afterPanoramaDeleted(MediaAsset asset) {
        if (asset.getKind() != MediaKind.PANORAMA) return;
        if (asset.getOwnerType() == MediaOwnerType.HOTEL) {
            normalizeScope(asset.getOwnerId(), null);
        } else {
            roomRepository.findById(asset.getOwnerId())
                    .ifPresent(room -> normalizeScope(room.getHotel().getId(), room));
        }
    }

    // Mỗi phạm vi (cấp hotel, hoặc 1 phòng) có ĐÚNG 1 scene entry nếu không rỗng.
    private void normalizeScope(Long hotelId, Room room) {
        List<PanoramaScene> scope = new ArrayList<>(scopeScenes(hotelId, room));
        if (scope.isEmpty()) return;
        scope.sort(Comparator.comparingInt(PanoramaScene::getSortOrder).thenComparing(PanoramaScene::getId));

        PanoramaScene keep = scope.stream().filter(PanoramaScene::isEntry).findFirst().orElse(scope.get(0));
        for (PanoramaScene s : scope) {
            boolean shouldBeEntry = s == keep;
            if (s.isEntry() != shouldBeEntry) {
                s.setEntry(shouldBeEntry);
                sceneRepository.save(s);
            }
        }
    }

    // ---------- helpers ----------

    private PanoramaScene findScene(String sceneId) {
        return sceneRepository.findById(sceneId).orElseThrow(() -> new NotFound("Panorama không tồn tại"));
    }

    private PanoramaScene findTargetScene(String sceneId) {
        return sceneRepository.findById(sceneId)
                .orElseThrow(() -> new NotFound("Panorama đích không còn tồn tại, hãy tải lại trang"));
    }

    private static RoomType roomTypeOf(Room room) {
        return room == null ? null : room.getRoomType();
    }

    private static Long idOf(RoomType roomType) {
        return roomType == null ? null : roomType.getId();
    }

    private static Long idOf(Room room) {
        return room == null ? null : room.getId();
    }

    // Các scene cùng phạm vi (cùng hotel-level, hoặc cùng 1 room).
    private List<PanoramaScene> scopeScenes(Long hotelId, Room room) {
        return room == null
                ? sceneRepository.findByHotel_IdAndRoomIsNull(hotelId)
                : sceneRepository.findByHotel_IdAndRoom_Id(hotelId, room.getId());
    }

    private void clearEntry(List<PanoramaScene> scenes) {
        for (PanoramaScene s : scenes) {
            if (s.isEntry()) {
                s.setEntry(false);
                sceneRepository.save(s);
            }
        }
    }

    private Map<String, List<HotspotDto>> loadHotspots(List<PanoramaScene> scenes) {
        if (scenes.isEmpty()) return Map.of();
        Set<String> ids = scenes.stream().map(PanoramaScene::getId).collect(Collectors.toCollection(HashSet::new));
        return hotspotRepository.findBySceneIds(ids).stream()
                .collect(Collectors.groupingBy(h -> h.getScene().getId(),
                        Collectors.mapping(this::toDto, Collectors.toList())));
    }

    private SceneDto toDto(PanoramaScene s, List<HotspotDto> hotspots) {
        return new SceneDto(s.getId(), s.getMedia().getId(), s.getMedia().getUrl(),
                idOf(s.getRoom()), idOf(s.getRoomType()),
                s.getNameVi(), s.getNameEn(), s.isEntry(), s.getSortOrder(), hotspots);
    }

    private HotspotDto toDto(PanoramaHotspot h) {
        return new HotspotDto(h.getId(), h.getType(), h.getYaw(), h.getPitch(), h.getNameVi(), h.getNameEn(),
                h.getDescriptionVi(), h.getDescriptionEn(),
                h.getTargetScene() == null ? null : h.getTargetScene().getId());
    }

    // Đưa yaw về (−180, 180] để dữ liệu nhất quán dù client gửi 190 hay −170.
    private static double normalizeYaw(double yaw) {
        double y = ((yaw + 180) % 360 + 360) % 360 - 180;
        return y == -180 ? 180 : y;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    // Cùng quy tắc sửa hotel ở HotelService.update_hotel: HOTEL_UPDATE_ALL,
    // hoặc HOTEL_UPDATE_OWN + đúng hotel của caller.
    private void assertCanEditHotel(Hotel hotel) throws Forbidden {
        if (authorizeUtil.check_role_all("HOTEL_UPDATE_ALL")) return;
        if (authorizeUtil.check_role_all("HOTEL_UPDATE_OWN")) {
            User caller = userRepository.getReferenceById(JwtUtils.getIdUserLogin());
            if (caller.getHotel() != null && caller.getHotel().getId().equals(hotel.getId())) return;
        }
        throw new Forbidden("You are not authorized to edit the tour of this hotel");
    }
}
