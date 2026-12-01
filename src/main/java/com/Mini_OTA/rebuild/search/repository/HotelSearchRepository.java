package com.Mini_OTA.rebuild.search.repository;

import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface HotelSearchRepository extends ElasticsearchRepository<HotelsDocuments, String> {
}
