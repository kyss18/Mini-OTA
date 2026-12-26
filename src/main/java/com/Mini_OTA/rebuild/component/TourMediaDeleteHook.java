package com.Mini_OTA.rebuild.component;

import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.repository.PanoramaHotspotRepository;
import com.Mini_OTA.rebuild.repository.PanoramaSceneRepository;
import com.Mini_OTA.rebuild.service.MediaDeleteHook;
import com.Mini_OTA.rebuild.service.TourService;
import com.Mini_OTA.rebuild.util.constant.MediaKind;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TourMediaDeleteHook implements MediaDeleteHook {
    private static final String HOTEL_SCOPE = "Hành lang / khách sạn";

    private final PanoramaSceneRepository sceneRepository;
    private final PanoramaHotspotRepository hotspotRepository;
    private final TourService tourService;

    public TourMediaDeleteHook(PanoramaSceneRepository sceneRepository, PanoramaHotspotRepository hotspotRepository,
                               TourService tourService) {
        this.sceneRepository = sceneRepository;
        this.hotspotRepository = hotspotRepository;
        this.tourService = tourService;
    }

    @Override
    public List<String> findBlockers(MediaAsset asset) {
        if (asset.getKind() != MediaKind.PANORAMA) return List.of();
        return sceneRepository.findIdByMediaId(asset.getId())
                .map(sceneId -> hotspotRepository.findIncoming(sceneId).stream()
                        .map(h -> describe(h.getScene().getNameVi(),
                                h.getScene().getRoom() == null ? null : Room.displayName(h.getScene().getRoom()), h.getNameVi()))
                        .toList())
                .orElse(List.of());
    }

    @Override
    public void onDeleted(MediaAsset asset) {
        tourService.afterPanoramaDeleted(asset);
    }

    @Override
    public List<String> findOwnerBlockers(MediaOwnerType ownerType, Long ownerId) {
        if (ownerType != MediaOwnerType.ROOM) return List.of();
        return hotspotRepository.findIncomingToRoom(ownerId).stream()
                .map(l -> describe(l.getSceneName(), l.getScopeName(), l.getHotspotName()))
                .toList();
    }

    private static String describe(String sceneName, String roomName, String hotspotName) {
        return "«" + sceneName + "» (" + (roomName == null ? HOTEL_SCOPE : roomName) + ") › hotspot «" + hotspotName + "»";
    }
}
