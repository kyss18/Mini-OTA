package com.Mini_OTA.rebuild.tour;

import com.Mini_OTA.rebuild.media.MediaAsset;
import com.Mini_OTA.rebuild.media.MediaDeleteHook;
import com.Mini_OTA.rebuild.media.MediaKind;
import org.springframework.stereotype.Component;

import java.util.List;

// Phần của module tour trong việc xoá ảnh (xem MediaService.delete):
//  - chặn xoá (409) khi panorama đang là ĐÍCH của hotspot thuộc panorama KHÁC,
//    kèm danh sách để người dùng thấy sẽ mất những hotspot nào;
//  - sau khi xoá, giữ đúng 1 scene bắt đầu cho phạm vi của ảnh vừa xoá.
// Hotspot xuất phát TỪ chính panorama bị xoá đi theo nó (không tính là chặn);
// hotspot của các panorama khác không trỏ tới nó thì không hề bị ảnh hưởng.
@Component
public class TourMediaDeleteHook implements MediaDeleteHook {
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
                        .map(h -> "«" + h.getScene().getNameVi() + "» (" + scopeLabel(h.getScene()) + ") › hotspot «"
                                + h.getNameVi() + "»")
                        .toList())
                .orElse(List.of());
    }

    @Override
    public void onDeleted(MediaAsset asset) {
        tourService.afterPanoramaDeleted(asset);
    }

    private static String scopeLabel(PanoramaScene scene) {
        return scene.getRoom() == null ? "Hành lang / khách sạn" : scene.getRoom().getName();
    }
}
