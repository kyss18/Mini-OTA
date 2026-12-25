package com.Mini_OTA.rebuild.component;

import com.Mini_OTA.rebuild.domain.PanoramaConfirmedEvent;
import com.Mini_OTA.rebuild.service.TourService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class TourProvisioner {
    private static final Logger log = LoggerFactory.getLogger(TourProvisioner.class);

    private final TourService tourService;

    public TourProvisioner(TourService tourService) {
        this.tourService = tourService;
    }

    @EventListener
    public void onPanoramaConfirmed(PanoramaConfirmedEvent event) {
        try {
            tourService.provisionForMedia(event.mediaId());
        } catch (Exception e) {
            log.warn("Chưa tự sinh được scene cho panorama {}: {}", event.mediaId(), e.getMessage());
        }
    }
}
