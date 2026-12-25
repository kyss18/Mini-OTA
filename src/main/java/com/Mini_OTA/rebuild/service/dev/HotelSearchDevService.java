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

@Service
@Profile("dev")
public class HotelSearchDevService {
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

    private static Query nameMatchQuery(String input) {
        String lower = fold(input);
        Query exact = Query.of(q -> q.term(t -> t.field("name.keyword").value(lower)));
        Query startsWith = Query.of(q -> q.prefix(p -> p.field("name.keyword").value(lower)));
        Query wordPrefix = Query.of(q -> q.matchPhrase(m -> m.field("name.prefix").query(input)));
        return Query.of(q -> q.disMax(d -> d
                .queries(constant(exact, EXACT_SCORE))
                .queries(constant(startsWith, STARTS_WITH_SCORE))
                .queries(constant(wordPrefix, WORD_PREFIX_SCORE))));
    }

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

    private ResSearchHotelDTO run(SearchMatchType type, Query main, List<Query> filters,
                                 List<SortOptions> sorts, boolean withDistance, boolean outsideMapArea,
                                 int page, int size) {
        long from = (long) page * size;
        boolean beyondWindow = from + size > MAX_RESULT_WINDOW;

        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> b.must(main).filter(filters)))
                .withSort(sorts)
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
