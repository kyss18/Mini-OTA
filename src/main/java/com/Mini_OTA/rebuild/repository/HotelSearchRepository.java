package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.HotelDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface HotelSearchRepository extends ElasticsearchRepository<HotelDocument,String> {
}
