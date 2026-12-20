package com.Mini_OTA.rebuild.search.event;

// Published when a hotel is deleted from MySQL; HotelSearchSyncListener removes
// the matching document from Elasticsearch after the transaction commits.
public record HotelDeletedEvent(String id) {
}
