package com.Mini_OTA.rebuild.search.event;

import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import com.Mini_OTA.rebuild.search.repository.HotelSearchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Dev-only: pushes a HotelsDocuments into Elasticsearch once the MySQL
// transaction that published it has committed.
// - rollback -> Spring drops the event, ES is never touched
// - commit   -> runs in the background (@Async), the client already has its response
// - ES error -> only logged; MySQL still has the hotel (fix by re-indexing)
@Component
@Profile("dev")
public class HotelSearchSyncListener {
    private static final Logger log = LoggerFactory.getLogger(HotelSearchSyncListener.class);

    private final HotelSearchRepository hotelSearchRepository;

    public HotelSearchSyncListener(HotelSearchRepository hotelSearchRepository) {
        this.hotelSearchRepository = hotelSearchRepository;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSaved(HotelsDocuments doc) {
        try {
            this.hotelSearchRepository.save(doc);
            log.info("[ES] Indexed hotel {}", doc.getId());
        } catch (Exception e) {
            log.error("[ES] Failed to index hotel {}: {}", doc.getId(), e.getMessage(), e);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDeleted(HotelDeletedEvent event) {
        try {
            this.hotelSearchRepository.deleteById(event.id());
            log.info("[ES] Deleted hotel {}", event.id());
        } catch (Exception e) {
            log.error("[ES] Failed to delete hotel {}: {}", event.id(), e.getMessage(), e);
        }
    }
}
