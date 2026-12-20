package com.Mini_OTA.rebuild.search.dto;

// Which kind of result a hotel search returned (decided on the full result
// set, not the current page).
public enum SearchMatchType {
    // name input matched the beginning of a word in the hotel name
    NAME_MATCH,
    // no NAME_MATCH: typo match on the first word of the hotel name
    FUZZY_MATCH,
    // no name/typo match: hotels around the map center, closest first
    // (empty when no center was sent or nothing is within the radius)
    NEARBY,
    // name input was blank: every hotel that passes the filters
    BROWSE
}
