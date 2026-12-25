package com.Mini_OTA.rebuild.services.Tour;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.domain.PanoramaScene;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Tour.TourResponse;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.MediaAssetRepository;
import com.Mini_OTA.rebuild.repository.PanoramaHotspotRepository;
import com.Mini_OTA.rebuild.repository.PanoramaSceneRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.TourService;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// PanoramaScene.roomType luôn = room.roomType; null với scene cấp hotel.
@ExtendWith(MockitoExtension.class)
class TourSceneRoomTypeTest {
    @Mock private PanoramaSceneRepository sceneRepository;
    @Mock private PanoramaHotspotRepository hotspotRepository;
    @Mock private MediaAssetRepository mediaAssetRepository;
    @Mock private HotelRepository hotelRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuthorizeUtil authorizeUtil;
    @InjectMocks private TourService tourService;

    private Hotel hotel;
    private RoomType deluxe;
    private Room room;

    @BeforeEach
    void setUp() {
        hotel = new Hotel();
        hotel.setId(1L);
        deluxe = new RoomType();
        deluxe.setId(3L);
        room = new Room();
        room.setId(10L);
        room.setHotel(hotel);
        room.setRoomType(deluxe);
    }

    private static MediaAsset panorama(MediaOwnerType ownerType, Long ownerId) {
        MediaAsset m = new MediaAsset();
        m.setId("m1");
        m.setKind(MediaKind.PANORAMA);
        m.setOwnerType(ownerType);
        m.setOwnerId(ownerId);
        return m;
    }

    private PanoramaScene savedScene() {
        ArgumentCaptor<PanoramaScene> saved = ArgumentCaptor.forClass(PanoramaScene.class);
        verify(sceneRepository).save(saved.capture());
        return saved.getValue();
    }

    @Test
    void roomPanorama_sceneGetsRoomTypeOfRoom() {
        when(mediaAssetRepository.findById("m1")).thenReturn(Optional.of(panorama(MediaOwnerType.ROOM, 10L)));
        when(roomRepository.findById(10L)).thenReturn(Optional.of(room));
        tourService.provisionForMedia("m1");
        PanoramaScene scene = savedScene();
        assertSame(room, scene.getRoom());
        assertSame(deluxe, scene.getRoomType());
    }

    @Test
    void hotelPanorama_sceneHasNoRoomAndNoRoomType() {
        when(mediaAssetRepository.findById("m1")).thenReturn(Optional.of(panorama(MediaOwnerType.HOTEL, 1L)));
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        tourService.provisionForMedia("m1");
        PanoramaScene scene = savedScene();
        assertNull(scene.getRoom());
        assertNull(scene.getRoomType());
    }

    // Scene tạo trước khi có cột room_type_id được bù lúc khởi động.
    @Test
    void ensureAllScenes_backfillsRoomTypeOfOldScene_andTourReturnsIt() {
        MediaAsset media = panorama(MediaOwnerType.ROOM, 10L);
        PanoramaScene old = new PanoramaScene();
        old.setId("s1");
        old.setMedia(media);
        old.setHotel(hotel);
        old.setRoom(room);
        old.setNameVi("Cũ");
        old.setEntry(true);
        when(mediaAssetRepository.findByKind(MediaKind.PANORAMA)).thenReturn(List.of(media));
        when(roomRepository.findById(10L)).thenReturn(Optional.of(room));
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        when(roomRepository.findByHotel_Id(1L)).thenReturn(List.of(room));
        when(mediaAssetRepository.findByOwnerTypeAndOwnerIdAndKindOrderBySortOrderAsc(any(), any(), any())).thenReturn(List.of());
        when(mediaAssetRepository.findByKindAndOwnerTypeAndOwnerIdInOrderBySortOrderAsc(
                eq(MediaKind.PANORAMA), eq(MediaOwnerType.ROOM), any())).thenReturn(List.of(media));
        when(sceneRepository.findTourScenes(1L)).thenReturn(List.of(old));

        tourService.ensureAllScenes();

        assertSame(deluxe, savedScene().getRoomType());
        TourResponse.SceneDto dto = tourService.getTour(1L, null).scenes().get(0);
        assertEquals(10L, dto.roomId());
        assertEquals(3L, dto.roomTypeId());
    }
}
