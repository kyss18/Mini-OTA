package com.Mini_OTA.rebuild.service.dev;

import co.elastic.clients.elasticsearch._types.DistanceUnit;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.search.SearchProperties;
import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import com.Mini_OTA.rebuild.search.dto.ReqSearchHotelDTO;
import com.Mini_OTA.rebuild.search.dto.ResSearchHotelDTO;
import com.Mini_OTA.rebuild.search.dto.ResSearchHotelItemDTO;
import com.Mini_OTA.rebuild.search.dto.SearchMatchType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.text.Normalizer;
import java.util.Locale;

// Dev-only search-as-you-type over the Elasticsearch "hotels" index.
//
// Result types, tried in order (the first with a non-empty FULL result set wins):
// 1. BROWSE      - blank name: location filter only, sorted by name, hotelId.
// 2. NAME_MATCH  - input matches the beginning of ANY word in the name
//                  (never the middle of a word). Ranked by tier:
//                    3 = exact full name, 2 = name starts with input,
//                    1 = a later word starts with input
//                  each tier is a constant score, ties -> name, then hotelId.
// 3. FUZZY_MATCH - typo match against ANY word of the name (input >= 3 chars,
//                  shorter input skips straight to NEARBY). Constant scores:
//                    20 = typo match on the first word (nameFirstWord),
//                    10 = every input word typo-matches some word of the name;
//                  both add up (30). Ties -> name, then hotelId.
//                  Two passes: STRICT fuzziness first ("AUTO": 3-5 chars = 1 typo);
//                  only if that finds nothing, LOOSE ("AUTO:3,5": 5+ chars = 2 typos,
//                  the most Elasticsearch allows) so the closest names are still
//                  suggested ("hateo" -> "Hotel ..."). Both passes are FUZZY_MATCH.
// 4. NEARBY      - hotels within app.search.nearby-radius-km of the map center,
//                  closest first. Empty when no center was sent.
//
// Location filter (same for every type):
//   provinceId only        -> provinceId (the map is ignored, even if sent)
//   wardId (+ provinceId)  -> wardId (+ provinceId) AND visible map box (if sent)
//                             (wardId without provinceId is allowed)
//   nothing selected       -> visible map box (if sent); no box -> no location filter
// The map center is never a filter: it is only used for NEARBY.
//
// Whole-country fallback (nothing selected + map box sent, name typed only):
//   NAME_MATCH in box -> NAME_MATCH anywhere -> FUZZY in box -> FUZZY anywhere -> NEARBY.
//   A result found outside the box has outsideMapArea = true so the frontend can
//   move the map to it ("nikko" with the map over Hanoi -> Hotel Nikko Saigon).
//   BROWSE and NEARBY never widen; a selected province/ward never widens.
//
// Matching ignores case AND Vietnamese/other accents: the index folds names
// (asciifolding) and the input is folded the same way (fold()), so "ho guom"
// finds "Khách sạn Hồ Gươm" and "Đà" finds "Da Nang".
//
// Input is validated with the Bean Validation rules on ReqSearchHotelDTO (the
// controller does it with @Valid; search() checks again so direct callers are safe),
// then normalized: name trimmed + whitespace collapsed, ids trimmed, blank -> null.
//
// matchType is chosen from the full result set (total hits), so a page past
// the end is empty but keeps the same matchType.
@Service
@Profile("dev")
public class HotelSearchDevService {
    // Elasticsearch refuses from + size beyond index.max_result_window (10,000).
    private static final int MAX_RESULT_WINDOW = 10_000;

    private static final float EXACT_SCORE = 3f;
    private static final float STARTS_WITH_SCORE = 2f;
    private static final float WORD_PREFIX_SCORE = 1f;

    private static final int FUZZY_MIN_LENGTH = 3;
    private static final float FUZZY_FIRST_WORD_SCORE = 20f;
    private static final float FUZZY_ANY_WORD_SCORE = 10f;
    private static final String FUZZY_STRICT = "AUTO";
    private static final String FUZZY_LOOSE = "AUTO:3,5";

    private static final SortOptions BY_SCORE = SortOptions.of(s -> s.score(sc -> sc.order(SortOrder.Desc)));
    private static final SortOptions BY_NAME = SortOptions.of(s -> s.field(f -> f.field("name.keyword").order(SortOrder.Asc)));
    private static final SortOptions BY_ID = SortOptions.of(s -> s.field(f -> f.field("hotelId").order(SortOrder.Asc)));

    private final ElasticsearchOperations elasticsearchOperations;
    private final SearchProperties searchProperties;
    private final Validator validator;

    public HotelSearchDevService(ElasticsearchOperations elasticsearchOperations, SearchProperties searchProperties,
                                 Validator validator) {
        this.elasticsearchOperations = elasticsearchOperations;
        this.searchProperties = searchProperties;
        this.validator = validator;
    }

    public ResSearchHotelDTO search(ReqSearchHotelDTO input) {
        validate(input);
        ReqSearchHotelDTO req = normalize(input);
        int page = req.pageOrDefault();
        int size = req.sizeOrDefault();
        List<Query> filters = locationFilters(req, true);

        if (req.getName() == null) {
            return run(SearchMatchType.BROWSE, Query.of(q -> q.matchAll(m -> m)), filters,
                    List.of(BY_NAME, BY_ID), false, false, page, size);
        }

        // "All destinations" + a map: if the name matches nothing inside the map,
        // search the same name over the whole country (outsideMapArea = true).
        boolean canWiden = req.getProvinceId() == null && req.getWardId() == null && req.hasViewport();
        List<Query> wideFilters = locationFilters(req, false);
        List<SortOptions> byScore = List.of(BY_SCORE, BY_NAME, BY_ID);

        String name = req.getName();
        ResSearchHotelDTO result = run(SearchMatchType.NAME_MATCH, nameMatchQuery(name), filters,
                byScore, false, false, page, size);
        if (result == null && canWiden) {
            result = run(SearchMatchType.NAME_MATCH, nameMatchQuery(name), wideFilters,
                    byScore, false, true, page, size);
        }
        if (result != null) {
            return result;
        }
        if (name.length() >= FUZZY_MIN_LENGTH) {
            result = fuzzy(name, filters, false, page, size);
            if (result == null && canWiden) {
                result = fuzzy(name, wideFilters, true, page, size);
            }
            if (result != null) {
                return result;
            }
        }
        if (req.hasCenter()) {
            result = run(SearchMatchType.NEARBY, nearbyQuery(req), filters,
                    List.of(byDistance(req), BY_ID), true, false, page, size);
        }
        return result != null ? result : empty(SearchMatchType.NEARBY, page, size);
    }

    // STRICT fuzziness first, LOOSE only if STRICT finds nothing (same filters).
    private ResSearchHotelDTO fuzzy(String name, List<Query> filters, boolean outsideMapArea, int page, int size) {
        for (String fuzziness : List.of(FUZZY_STRICT, FUZZY_LOOSE)) {
            ResSearchHotelDTO result = run(SearchMatchType.FUZZY_MATCH, fuzzyQuery(name, fuzziness), filters,
                    List.of(BY_SCORE, BY_NAME, BY_ID), false, outsideMapArea, page, size);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    // ---- validation + normalization ----

    // Same rules as @Valid in the controller (annotations on ReqSearchHotelDTO), for
    // callers that skip the controller. 400 via ExceptionMessageArrayList.
    private void validate(ReqSearchHotelDTO req) {
        List<String> errors = this.validator.validate(req).stream()
                .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                .map(ConstraintViolation::getMessage)
                .distinct()
                .toList();
        if (!errors.isEmpty()) {
            throw new ExceptionMessageArrayList(new ArrayList<>(errors));
        }
    }

    // Copy with name trimmed + inner whitespace collapsed, ids trimmed; blank -> null.
    static ReqSearchHotelDTO normalize(ReqSearchHotelDTO in) {
        ReqSearchHotelDTO out = new ReqSearchHotelDTO();
        out.setName(clean(in.getName() == null ? null : in.getName().replaceAll("\\s+", " ")));
        out.setProvinceId(clean(in.getProvinceId()));
        out.setWardId(clean(in.getWardId()));
        out.setNorth(in.getNorth());
        out.setSouth(in.getSouth());
        out.setEast(in.getEast());
        out.setWest(in.getWest());
        out.setCenterLat(in.getCenterLat());
        out.setCenterLon(in.getCenterLon());
        out.setPage(in.getPage());
        out.setSize(in.getSize());
        return out;
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    // ---- queries ----

    // dis_max keeps the HIGHEST tier score (not the sum), so every hotel in a
    // tier scores exactly the same.
    private static Query nameMatchQuery(String input) {
        String lower = fold(input);
        Query exact = Query.of(q -> q.term(t -> t.field("name.keyword").value(lower)));
        Query startsWith = Query.of(q -> q.prefix(p -> p.field("name.keyword").value(lower)));
        // match_phrase on edge n-grams: every input word must be the start of a
        // name word, in the same order ("Sparrow Pa" -> "Sparrow Passage ...").
        Query wordPrefix = Query.of(q -> q.matchPhrase(m -> m.field("name.prefix").query(input)));
        return Query.of(q -> q.disMax(d -> d
                .queries(constant(exact, EXACT_SCORE))
                .queries(constant(startsWith, STARTS_WITH_SCORE))
                .queries(constant(wordPrefix, WORD_PREFIX_SCORE))));
    }

    // Both clauses get the same normalized input. prefix_length 1: the first
    // letter must be right (fewer, more relevant suggestions).
    //   "oryginal" -> Fusion Original Saigon Centre (later word, 10)
    //   "occean"   -> Ocean Pearl Hotel (first word + word, 30) before Blue Ocean Suites (10)
    private static Query fuzzyQuery(String input, String fuzziness) {
        String lower = fold(input);
        Query firstWord = Query.of(q -> q.fuzzy(f -> f
                .field("nameFirstWord").value(lower).fuzziness(fuzziness).prefixLength(1)));
        Query anyWord = Query.of(q -> q.match(m -> m
                .field("name").query(lower).fuzziness(fuzziness).prefixLength(1).operator(Operator.And)));
        return Query.of(q -> q.bool(b -> b
                .should(constant(firstWord, FUZZY_FIRST_WORD_SCORE))
                .should(constant(anyWord, FUZZY_ANY_WORD_SCORE))
                .minimumShouldMatch("1")));
    }

    // Lowercase + strip accents, like the index's lowercase + asciifolding, for the
    // term-level queries (term / prefix / fuzzy) that send the value as-is.
    // "đ" has no combining mark, so it is mapped by hand.
    public static String fold(String input) {
        String noMarks = Normalizer.normalize(input.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return noMarks.replace('đ', 'd');
    }

    private Query nearbyQuery(ReqSearchHotelDTO req) {
        String distance = this.searchProperties.getNearbyRadiusKm() + "km";
        return Query.of(q -> q.geoDistance(g -> g
                .field("location")
                .distance(distance)
                .location(l -> l.latlon(ll -> ll.lat(req.getCenterLat()).lon(req.getCenterLon())))));
    }

    private static SortOptions byDistance(ReqSearchHotelDTO req) {
        return SortOptions.of(s -> s.geoDistance(g -> g
                .field("location")
                .location(l -> l.latlon(ll -> ll.lat(req.getCenterLat()).lon(req.getCenterLon())))
                .order(SortOrder.Asc)
                .unit(DistanceUnit.Kilometers)));
    }

    private static Query constant(Query filter, float score) {
        return Query.of(q -> q.constantScore(c -> c.filter(filter).boost(score)));
    }

    // Location filter shared by every result type; see the class comment.
    // withViewport = false drops the map box (used for the whole-country fallback).
    private static List<Query> locationFilters(ReqSearchHotelDTO req, boolean withViewport) {
        List<Query> filters = new ArrayList<>();
        boolean province = req.getProvinceId() != null;
        boolean ward = req.getWardId() != null;
        if (province) {
            filters.add(term("provinceId", req.getProvinceId()));
        }
        if (ward) {
            filters.add(term("wardId", req.getWardId()));
        }
        // Province only = the whole province, ignore the map.
        boolean useMap = ward || !province;
        if (withViewport && useMap && req.hasViewport()) {
            filters.add(Query.of(q -> q.geoBoundingBox(g -> g
                    .field("location")
                    .boundingBox(b -> b.tlbr(t -> t
                            .topLeft(tl -> tl.latlon(ll -> ll.lat(req.getNorth()).lon(req.getWest())))
                            .bottomRight(br -> br.latlon(ll -> ll.lat(req.getSouth()).lon(req.getEast()))))))));
        }
        return filters;
    }

    private static Query term(String field, String value) {
        return Query.of(q -> q.term(t -> t.field(field).value(value)));
    }

    // ---- execution ----

    // Runs one result type. Returns null when the FULL result set is empty
    // (except BROWSE), so the caller can fall through to the next type.
    private ResSearchHotelDTO run(SearchMatchType type, Query main, List<Query> filters,
                                 List<SortOptions> sorts, boolean withDistance, boolean outsideMapArea,
                                 int page, int size) {
        long from = (long) page * size;
        boolean beyondWindow = from + size > MAX_RESULT_WINDOW;

        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b.must(main).filter(filters)))
                .withSort(sorts)
                // Past the 10k window only count the hits (page 0, size 1) and return an empty page.
                .withPageable(beyondWindow ? PageRequest.of(0, 1) : PageRequest.of(page, size))
                .withTrackTotalHits(true)
                .build();
        SearchHits<HotelsDocuments> hits = this.elasticsearchOperations.search(query, HotelsDocuments.class);

        long total = hits.getTotalHits();
        if (total == 0 && type != SearchMatchType.BROWSE) {
            return null;
        }
        List<ResSearchHotelItemDTO> items = beyondWindow
                ? List.of()
                : hits.getSearchHits().stream()
                        .map(hit -> ResSearchHotelItemDTO.from(hit.getContent(), withDistance ? distanceKm(hit) : null))
                        .toList();
        boolean hasNext = !beyondWindow && from + size < Math.min(total, MAX_RESULT_WINDOW);
        return new ResSearchHotelDTO(type, items, page, size, hasNext, outsideMapArea);
    }

    // The geo-distance sort is the first sort for NEARBY, so its value is the distance in km.
    private static Double distanceKm(SearchHit<HotelsDocuments> hit) {
        List<Object> values = hit.getSortValues();
        if (values == null || values.isEmpty() || !(values.get(0) instanceof Number n)) {
            return null;
        }
        return Math.round(n.doubleValue() * 1000) / 1000.0;
    }

    private static ResSearchHotelDTO empty(SearchMatchType type, int page, int size) {
        return new ResSearchHotelDTO(type, List.of(), page, size, false);
    }
}
