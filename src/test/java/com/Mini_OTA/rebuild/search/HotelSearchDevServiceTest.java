package com.Mini_OTA.rebuild.search;

import org.junit.jupiter.api.Tag;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.rest5_client.Rest5ClientTransport;
import co.elastic.clients.transport.rest5_client.low_level.Rest5Client;
import com.Mini_OTA.rebuild.controller.dev.HotelDevController;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.Ward;
import com.Mini_OTA.rebuild.error.Global_exception;
import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import com.Mini_OTA.rebuild.search.dto.ReqSearchHotelDTO;
import com.Mini_OTA.rebuild.search.dto.ResSearchHotelDTO;
import com.Mini_OTA.rebuild.search.dto.ResSearchHotelItemDTO;
import com.Mini_OTA.rebuild.search.dto.SearchMatchType;
import com.Mini_OTA.rebuild.service.dev.HotelDevService;
import com.Mini_OTA.rebuild.service.dev.HotelSearchDevService;
import com.Mini_OTA.rebuild.service.dev.HotelSeedDevService;
import com.Mini_OTA.rebuild.service.dev.RoomTypeSeedDevService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Runs the dev hotel search against a real, throwaway Elasticsearch with the
// real "hotels" mapping (HotelsDocuments + hotels-settings.json). No Spring
// context, no MySQL. Needs Docker.
// Tagged like the other integration tests so CI (-PunitOnly) skips it: pulling
// and starting the Elasticsearch container times out on GitHub runners.
@Tag("mysql")
@Testcontainers
class HotelSearchDevServiceTest {

    @Container
    static final ElasticsearchContainer ES = new ElasticsearchContainer(
            DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:9.5.6-arm64")
                    .asCompatibleSubstituteFor("docker.elastic.co/elasticsearch/elasticsearch"))
            .withEnv("xpack.security.enabled", "false")
            .withEnv("ES_JAVA_OPTS", "-Xms512m -Xmx512m");

    // Visible map around central Hanoi (Hoàn Kiếm / Ba Đình).
    static final double HN_N = 21.05, HN_S = 21.01, HN_E = 105.87, HN_W = 105.83;
    static final double HN_CENTER_LAT = 21.0331, HN_CENTER_LON = 105.8543; // Hanoi Pearl Hotel
    // Visible map over Ho Chi Minh City (no sample hotel there).
    static final double HCM_N = 10.79, HCM_S = 10.76, HCM_E = 106.77, HCM_W = 106.52;
    static final double HCM_CENTER_LAT = 10.775, HCM_CENTER_LON = 106.70;

    static HotelSearchDevService service;

    @BeforeAll
    static void setUp() {
        // Built by hand: ElasticsearchClients.createImperative(...) has an overload
        // that needs the legacy RestClient, which isn't on the classpath.
        Rest5Client restClient = Rest5Client.builder(URI.create("http://" + ES.getHttpHostAddress())).build();
        ElasticsearchClient client = new ElasticsearchClient(
                new Rest5ClientTransport(restClient, new JacksonJsonpMapper()));
        ElasticsearchTemplate template = new ElasticsearchTemplate(client);

        IndexOperations index = template.indexOps(HotelsDocuments.class);
        if (index.exists()) {
            index.delete();
        }
        index.createWithMapping();

        Province haNoi = province("01", "Hà Nội");
        Province daNang = province("48", "Đà Nẵng");
        Ward baDinh = ward("00004", "Ba Đình", haNoi);
        Ward tayHo = ward("00091", "Tây Hồ", haNoi);
        Ward haiChau = ward("20194", "Hải Châu", daNang);
        Province hcm = province("79", "Hồ Chí Minh");
        Ward thuDuc = ward("26794", "Thủ Đức", hcm);

        template.save(List.of(
                // inside the Hanoi viewport, all within ~0.4 km of the center
                doc(1L, "Hanoi Pearl Hotel", baDinh, "21.0331", "105.8543"),
                doc(25L, "Lakeside Sparrow Hotel", baDinh, "21.0298", "105.8539"),
                doc(46L, "Sparrow Passage Boutique", baDinh, "21.0326", "105.8529"),
                doc(47L, "Indigo Sparrow Inn", baDinh, "21.0326", "105.8525"),
                // Hanoi, but north of the viewport (West Lake)
                doc(8L, "West Lake Sparrow Resort", tayHo, "21.0680", "105.8180"),
                // Đà Nẵng
                doc(7L, "Ocean Breeze", haiChau, "16.0544", "108.2022"),
                // Hồ Chí Minh (Thủ Đức): outside the HCM viewport and > 3 km from its center
                doc(101L, "Fusion Original Saigon Centre", thuDuc, "10.8500", "106.7700"),
                doc(102L, "Fusion Suites Saigon", thuDuc, "10.8510", "106.7710"),
                doc(103L, "Saigon Riverside Hotel", thuDuc, "10.8520", "106.7720"),
                doc(104L, "Ocean Pearl Hotel", thuDuc, "10.8530", "106.7730"),
                doc(105L, "Ocean View Resort", thuDuc, "10.8540", "106.7740"),
                doc(106L, "Blue Ocean Suites", thuDuc, "10.8550", "106.7750"),
                // accented names (asciifolding)
                doc(201L, "Khách sạn Hồ Gươm", thuDuc, "10.8560", "106.7760"),
                doc(202L, "Nhà nghỉ Đà Lạt Xanh", thuDuc, "10.8570", "106.7770"),
                doc(203L, "Mövenpick Resort Cam Ranh", thuDuc, "10.8580", "106.7780")));
        index.refresh();

        SearchProperties props = new SearchProperties(); // nearbyRadiusKm = 3
        service = new HotelSearchDevService(template, props,
                Validation.buildDefaultValidatorFactory().getValidator());
    }

    // ---- name matching (no map) ----

    @Test
    void singleLetterI_includesIndigo() {
        ResSearchHotelDTO res = search("I");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).contains("Indigo Sparrow Inn");
    }

    @Test
    void ind_includesIndigo() {
        ResSearchHotelDTO res = search("Ind");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).contains("Indigo Sparrow Inn");
    }

    @Test
    void spa_startsWithFirst_thenOthersByName() {
        ResSearchHotelDTO res = search("Spa");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Sparrow Passage Boutique",
                "Indigo Sparrow Inn", "Lakeside Sparrow Hotel", "West Lake Sparrow Resort");
    }

    @Test
    void sparrow_sameOrderAsSpa() {
        assertThat(names(search("Sparrow"))).containsExactly("Sparrow Passage Boutique",
                "Indigo Sparrow Inn", "Lakeside Sparrow Hotel", "West Lake Sparrow Resort");
    }

    @Test
    void sparrowPa_keepsWordOrder() {
        ResSearchHotelDTO res = search("Sparrow Pa");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Sparrow Passage Boutique");
    }

    @Test
    void exactFullName_first() {
        ResSearchHotelDTO res = search("Indigo Sparrow Inn");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res).get(0)).isEqualTo("Indigo Sparrow Inn");
    }

    @Test
    void typo_fallsBackToFuzzy() {
        ResSearchHotelDTO res = search("Indgo");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).contains("Indigo Sparrow Inn");
    }

    @Test
    void middleOfWord_isNotANameMatch() {
        ResSearchHotelDTO res = search("digo");
        assertThat(res.getMatchType()).isNotEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).doesNotContain("Indigo Sparrow Inn");
    }

    @Test
    void caseInsensitive() {
        assertThat(names(search("SPARROW"))).hasSize(4);
    }

    @Test
    void itemsCarryCoordinates_andNoDistanceOutsideNearby() {
        ResSearchHotelItemDTO pearl = search("Hanoi Pearl").getItems().get(0);
        assertThat(pearl.getHotelId()).isEqualTo(1L);
        assertThat(pearl.getLat()).isEqualTo(21.0331);
        assertThat(pearl.getLon()).isEqualTo(105.8543);
        assertThat(pearl.getDistanceKm()).isNull();
    }

    // ---- FUZZY_MATCH on any word of the name ----

    @Test
    void oryginal_matchesALaterWord() {
        ResSearchHotelDTO res = search("oryginal");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Fusion Original Saigon Centre");
    }

    @Test
    void fussion_matchesBothFusionHotelsByName() {
        ResSearchHotelDTO res = search("fussion");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Fusion Original Saigon Centre", "Fusion Suites Saigon");
    }

    @Test
    void sagon_firstWordBeforeLaterWord_thenByName() {
        ResSearchHotelDTO res = search("sagon");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Saigon Riverside Hotel",
                "Fusion Original Saigon Centre", "Fusion Suites Saigon");
    }

    @Test
    void occean_firstWordHotelsThenLaterWordHotels() {
        ReqSearchHotelDTO req = req("occean");
        req.setProvinceId("79"); // keep Đà Nẵng's Ocean Breeze out of the list
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Ocean Pearl Hotel", "Ocean View Resort", "Blue Ocean Suites");
    }

    @Test
    void twoTypos_inFiveLetterWord_stillSuggestsClosestNames() {
        // "hutol" is 2 typos from "hotel" (5 chars): the STRICT pass allows only 1,
        // so only the LOOSE pass finds it. "Hotel" is never the first word -> all 10, A-Z.
        ResSearchHotelDTO res = search("hutol");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Hanoi Pearl Hotel", "Lakeside Sparrow Hotel",
                "Ocean Pearl Hotel", "Saigon Riverside Hotel");
    }

    @Test
    void strictPassWins_looseNotUsedWhenStrictFindsSomething() {
        // "oceen" is 1 typo from "ocean": the STRICT pass answers, LOOSE never runs
        ReqSearchHotelDTO req = req("oceen");
        req.setProvinceId("79");
        assertThat(names(service.search(req)))
                .containsExactly("Ocean Pearl Hotel", "Ocean View Resort", "Blue Ocean Suites");
    }

    @Test
    void shortInput_neverFuzzyMatches() {
        // "fu" is a word prefix -> NAME_MATCH, not FUZZY_MATCH
        ResSearchHotelDTO res = search("fu");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Fusion Original Saigon Centre", "Fusion Suites Saigon");

        // no name match in Hà Nội -> skips FUZZY_MATCH straight to NEARBY
        ReqSearchHotelDTO inHanoi = req("fu");
        inHanoi.setProvinceId("01");
        ResSearchHotelDTO hanoi = service.search(inHanoi);
        assertThat(hanoi.getMatchType()).isEqualTo(SearchMatchType.NEARBY);
        assertThat(hanoi.getItems()).isEmpty();
    }

    @Test
    void fuzzyMatch_respectsLocationFilter() {
        ReqSearchHotelDTO req = req("oryginal");
        req.setProvinceId("01");
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NEARBY);
        assertThat(res.getItems()).isEmpty();
    }

    @Test
    void fuzzyMatch_matchTypeKeptPastTheLastPage() {
        ReqSearchHotelDTO req = req("fussion");
        req.setSize(1);
        req.setPage(0);
        assertThat(service.search(req).isHasNext()).isTrue();
        req.setPage(5);
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getItems()).isEmpty();
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
    }

    // ---- accents (asciifolding): with or without diacritics, any case ----

    @Test
    void noAccents_findsAccentedName() {
        ResSearchHotelDTO res = search("ho guom");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Khách sạn Hồ Gươm");
    }

    @Test
    void withAccents_anyCase_findsAccentedName() {
        assertThat(names(search("Hồ Gươm"))).containsExactly("Khách sạn Hồ Gươm");
        assertThat(names(search("HỒ GƯƠM"))).containsExactly("Khách sạn Hồ Gươm");
    }

    @Test
    void fullNameWithoutAccents_isExactMatch() {
        assertThat(names(search("khach san ho guom")).get(0)).isEqualTo("Khách sạn Hồ Gươm");
    }

    @Test
    void dStroke_foldsToD() {
        assertThat(names(search("da lat"))).containsExactly("Nhà nghỉ Đà Lạt Xanh");
        assertThat(names(search("Đà Lạt"))).containsExactly("Nhà nghỉ Đà Lạt Xanh");
        assertThat(names(search("đa"))).contains("Nhà nghỉ Đà Lạt Xanh");
    }

    @Test
    void foreignAccents_areFoldedToo() {
        ResSearchHotelDTO res = search("movenpick");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Mövenpick Resort Cam Ranh");
    }

    @Test
    void typoWithoutAccents_stillFuzzyMatchesAccentedName() {
        ResSearchHotelDTO res = search("guomm");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Khách sạn Hồ Gươm");
    }

    @Test
    void fold_matchesTheIndexFolding() {
        assertThat(HotelSearchDevService.fold("Đà Lạt")).isEqualTo("da lat");
        assertThat(HotelSearchDevService.fold("Khách sạn Hồ Gươm")).isEqualTo("khach san ho guom");
        assertThat(HotelSearchDevService.fold("Mövenpick")).isEqualTo("movenpick");
    }

    // ---- viewport / nearby (requirement section 8) ----

    @Test
    void hanoiViewport_sparrow_onlyHotelsInsideTheBox() {
        ReqSearchHotelDTO req = hanoiViewport("Sparrow");
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly(
                "Sparrow Passage Boutique", "Indigo Sparrow Inn", "Lakeside Sparrow Hotel");
    }

    @Test
    void hanoiViewport_typo_isFuzzyMatch() {
        ResSearchHotelDTO res = service.search(hanoiViewport("Indgo"));
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Indigo Sparrow Inn");
        assertThat(res.isOutsideMapArea()).isFalse();
    }

    // ---- whole-country fallback: no province/ward, nothing matches inside the map ----

    @Test
    void hanoiViewport_matchInsideBox_staysInsideTheBox() {
        ResSearchHotelDTO res = service.search(hanoiViewport("Sparrow"));
        assertThat(names(res)).doesNotContain("West Lake Sparrow Resort");
        assertThat(res.isOutsideMapArea()).isFalse();
    }

    @Test
    void hanoiViewport_nameOnlyInHcm_fallsBackToWholeCountry() {
        ResSearchHotelDTO res = service.search(hanoiViewport("Fusion"));
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Fusion Original Saigon Centre", "Fusion Suites Saigon");
        assertThat(res.isOutsideMapArea()).isTrue();
    }

    @Test
    void hanoiViewport_typoOnlyInHcm_fallsBackToWholeCountryFuzzy() {
        ResSearchHotelDTO res = service.search(hanoiViewport("fussion"));
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).contains("Fusion Original Saigon Centre", "Fusion Suites Saigon");
        assertThat(res.isOutsideMapArea()).isTrue();
    }

    @Test
    void wholeCountryFallback_keepsTypeAndFlagPastTheLastPage() {
        ReqSearchHotelDTO req = hanoiViewport("Fusion");
        req.setSize(1);
        req.setPage(0);
        ResSearchHotelDTO first = service.search(req);
        assertThat(first.isHasNext()).isTrue();
        assertThat(first.isOutsideMapArea()).isTrue();

        req.setPage(5);
        ResSearchHotelDTO past = service.search(req);
        assertThat(past.getItems()).isEmpty();
        assertThat(past.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(past.isOutsideMapArea()).isTrue();
    }

    @Test
    void wardSelected_neverWidens() {
        ReqSearchHotelDTO req = hcmViewport("Sparrow");
        req.setProvinceId("01");
        req.setWardId("00004");
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getItems()).isEmpty();
        assertThat(res.isOutsideMapArea()).isFalse();
    }

    @Test
    void noMatchAnywhere_isNearby_notOutsideMapArea() {
        ReqSearchHotelDTO req = hanoiViewport("xyz");
        req.setCenterLat(HN_CENTER_LAT);
        req.setCenterLon(HN_CENTER_LON);
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NEARBY);
        assertThat(res.isOutsideMapArea()).isFalse();
    }

    @Test
    void hanoiViewportAndCenter_noMatch_isNearbyClosestFirst() {
        ReqSearchHotelDTO req = hanoiViewport("xyz");
        req.setCenterLat(HN_CENTER_LAT);
        req.setCenterLon(HN_CENTER_LON);
        ResSearchHotelDTO res = service.search(req);

        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NEARBY);
        assertThat(names(res)).containsExactly("Hanoi Pearl Hotel",
                "Sparrow Passage Boutique", "Indigo Sparrow Inn", "Lakeside Sparrow Hotel");
        List<Double> distances = res.getItems().stream().map(ResSearchHotelItemDTO::getDistanceKm).toList();
        assertThat(distances).doesNotContainNull().isSorted().allMatch(d -> d <= 3.0);
        assertThat(distances.get(0)).isLessThan(0.01);
    }

    @Test
    void hcmViewportAndCenter_noMatch_isNearbyEmpty() {
        ReqSearchHotelDTO req = hcmViewport("xyz");
        req.setCenterLat(HCM_CENTER_LAT);
        req.setCenterLon(HCM_CENTER_LON);
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NEARBY);
        assertThat(res.getItems()).isEmpty();
        assertThat(res.isHasNext()).isFalse();
    }

    @Test
    void noCenter_noMatch_isNearbyEmpty() {
        ResSearchHotelDTO res = search("xyz");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NEARBY);
        assertThat(res.getItems()).isEmpty();
    }

    @Test
    void provinceOnly_ignoresTheMap() {
        ReqSearchHotelDTO req = hcmViewport("Sparrow");
        req.setProvinceId("01");
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Sparrow Passage Boutique",
                "Indigo Sparrow Inn", "Lakeside Sparrow Hotel", "West Lake Sparrow Resort");
    }

    @Test
    void provinceAndWard_alsoUseTheMap() {
        ReqSearchHotelDTO req = hcmViewport("Sparrow");
        req.setProvinceId("01");
        req.setWardId("00004");
        // ward Ba Đình AND the HCM box -> nothing; no center -> NEARBY empty
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getItems()).isEmpty();

        ReqSearchHotelDTO inHanoi = hanoiViewport("Sparrow");
        inHanoi.setProvinceId("01");
        inHanoi.setWardId("00004");
        assertThat(names(service.search(inHanoi))).containsExactly(
                "Sparrow Passage Boutique", "Indigo Sparrow Inn", "Lakeside Sparrow Hotel");
    }

    @Test
    void filtersApplyToFuzzyMatch() {
        ReqSearchHotelDTO req = req("Ocaen");
        req.setProvinceId("01");
        assertThat(service.search(req).getItems()).isEmpty();

        req.setProvinceId("48");
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.FUZZY_MATCH);
        assertThat(names(res)).containsExactly("Ocean Breeze");
    }

    @Test
    void blankName_browsesFilteredHotelsByName() {
        ReqSearchHotelDTO req = req("  ");
        req.setWardId("00004");
        ResSearchHotelDTO res = service.search(req);
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.BROWSE);
        assertThat(names(res)).containsExactly("Hanoi Pearl Hotel",
                "Indigo Sparrow Inn", "Lakeside Sparrow Hotel", "Sparrow Passage Boutique");
    }

    // ---- paging ----

    @Test
    void paging_hasNextAndSameMatchTypePastTheEnd() {
        ReqSearchHotelDTO req = req("Sparrow");
        req.setSize(2);

        req.setPage(0);
        ResSearchHotelDTO p0 = service.search(req);
        assertThat(names(p0)).containsExactly("Sparrow Passage Boutique", "Indigo Sparrow Inn");
        assertThat(p0.isHasNext()).isTrue();

        req.setPage(1);
        ResSearchHotelDTO p1 = service.search(req);
        assertThat(names(p1)).containsExactly("Lakeside Sparrow Hotel", "West Lake Sparrow Resort");
        assertThat(p1.isHasNext()).isFalse();

        req.setPage(5);
        ResSearchHotelDTO p5 = service.search(req);
        assertThat(p5.getItems()).isEmpty();
        assertThat(p5.isHasNext()).isFalse();
        assertThat(p5.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
    }

    @Test
    void defaultsArePage0Size20() {
        ResSearchHotelDTO res = search("Sparrow");
        assertThat(res.getPage()).isZero();
        assertThat(res.getSize()).isEqualTo(20);
    }

    // ---- normalization ----

    @Test
    void nameIsTrimmedAndWhitespaceCollapsed() {
        ResSearchHotelDTO res = search("   Sparrow    Pa  ");
        assertThat(res.getMatchType()).isEqualTo(SearchMatchType.NAME_MATCH);
        assertThat(names(res)).containsExactly("Sparrow Passage Boutique");
    }

    @Test
    void blankIds_areTreatedAsNotSent() {
        ReqSearchHotelDTO req = req("Sparrow");
        req.setProvinceId("  ");
        req.setWardId("");
        assertThat(names(service.search(req))).hasSize(4);
    }

    @Test
    void wardWithoutProvince_filtersByWard() {
        ReqSearchHotelDTO req = req("Sparrow");
        req.setWardId(" 00091 ");
        assertThat(names(service.search(req))).containsExactly("West Lake Sparrow Resort");
    }

    // ---- validation ----

    @Test
    void southAboveNorth_isRejected() {
        ReqSearchHotelDTO req = hanoiViewport("Sparrow");
        req.setSouth(21.10);
        assertRejected(req, "south must be less than north");
    }

    @Test
    void latitudeOutOfRange_isRejected() {
        ReqSearchHotelDTO req = req("Sparrow");
        req.setCenterLat(106.0);
        req.setCenterLon(105.85);
        assertRejected(req, "centerLat must be between -90 and 90");
    }

    @Test
    void longitudeOutOfRange_isRejected() {
        ReqSearchHotelDTO req = hanoiViewport("Sparrow");
        req.setEast(200.0);
        assertRejected(req, "east must be between -180 and 180");
    }

    @Test
    void partialBounds_isRejected() {
        ReqSearchHotelDTO req = req("Sparrow");
        req.setNorth(21.05);
        req.setSouth(21.01);
        assertRejected(req, "Send all four map bounds (north, south, east, west) or none");
    }

    @Test
    void halfACenter_isRejected() {
        ReqSearchHotelDTO req = req("Sparrow");
        req.setCenterLat(21.03);
        assertRejected(req, "Send both centerLat and centerLon or neither");
    }

    @Test
    void badPaging_isRejected() {
        ReqSearchHotelDTO req = req("Sparrow");
        req.setPage(-1);
        req.setSize(101);
        assertThatThrownBy(() -> service.search(req))
                .isInstanceOfSatisfying(ExceptionMessageArrayList.class, e -> assertThat(e.getErrors())
                        .contains("page must be >= 0", "size must be between 1 and 100"));
    }

    @Test
    void invalidInput_overHttp_is400() throws Exception {
        MockMvc mvc = mvc(service);

        mvc.perform(post("/api/v1/dev/hotels/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sparrow\",\"north\":21.0,\"south\":21.5,\"east\":105.87,\"west\":105.83}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/dev/hotels/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sparrow\",\"centerLat\":106,\"centerLon\":105.85}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/dev/hotels/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sparrow\"}"))
                .andExpect(status().isOk());
    }

    // ---- HTTP contract: exactly the body the frontend sends ----

    private static final String FULL_BODY = """
            {"name":"Sparrow","provinceId":"01","wardId":"00004",
             "north":21.05,"south":21.01,"east":105.87,"west":105.83,
             "centerLat":21.0331,"centerLon":105.8543,"page":1,"size":5}""";

    private static final String ONLY_NAME_BODY = """
            {"name":"Sparrow","provinceId":null,"wardId":null,
             "north":null,"south":null,"east":null,"west":null,
             "centerLat":null,"centerLon":null,"page":null,"size":null}""";

    @Test
    void fullBody_bindsEveryField_centerNotSwapped() throws Exception {
        HotelSearchDevService mockService = mock(HotelSearchDevService.class);
        when(mockService.search(any())).thenReturn(new ResSearchHotelDTO(SearchMatchType.BROWSE, List.of(), 0, 20, false));
        MockMvc mvc = mvc(mockService);

        mvc.perform(post(SEARCH_URL).contentType(MediaType.APPLICATION_JSON).content(FULL_BODY))
                .andExpect(status().isOk());

        ArgumentCaptor<ReqSearchHotelDTO> captor = ArgumentCaptor.forClass(ReqSearchHotelDTO.class);
        verify(mockService).search(captor.capture());
        ReqSearchHotelDTO bound = captor.getValue();
        assertThat(bound.getName()).isEqualTo("Sparrow");
        assertThat(bound.getProvinceId()).isEqualTo("01");
        assertThat(bound.getWardId()).isEqualTo("00004");
        assertThat(bound.getNorth()).isEqualTo(21.05);
        assertThat(bound.getSouth()).isEqualTo(21.01);
        assertThat(bound.getEast()).isEqualTo(105.87);
        assertThat(bound.getWest()).isEqualTo(105.83);
        assertThat(bound.getCenterLat()).isEqualTo(21.0331);
        assertThat(bound.getCenterLon()).isEqualTo(105.8543);
        assertThat(bound.getPage()).isEqualTo(1);
        assertThat(bound.getSize()).isEqualTo(5);
        assertThat(bound.hasViewport()).isTrue();
        assertThat(bound.hasCenter()).isTrue();
    }

    @Test
    void onlyName_allOthersNull_defaultsAndNoLocationFilter() throws Exception {
        mvc(service).perform(post(SEARCH_URL).contentType(MediaType.APPLICATION_JSON).content(ONLY_NAME_BODY))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"page\":0")))
                .andExpect(content().string(containsString("\"size\":20")))
                // no location filter: the Tây Hồ hotel outside the Hanoi box is included
                .andExpect(content().string(containsString("West Lake Sparrow Resort")));
    }

    @Test
    void unknownField_zoom_isIgnored() throws Exception {
        expectStatus("{\"name\":\"Sparrow\",\"zoom\":14.5}", 200, null);
    }

    @Test
    void onlyThreeBounds_is400() throws Exception {
        expectStatus("{\"name\":\"Sparrow\",\"north\":21.05,\"south\":21.01,\"east\":105.87}", 400,
                "Send all four map bounds (north, south, east, west) or none");
    }

    @Test
    void southAboveNorth_is400() throws Exception {
        expectStatus("{\"name\":\"Sparrow\",\"north\":21.0,\"south\":21.5,\"east\":105.87,\"west\":105.83}", 400,
                "south must be less than north");
    }

    @Test
    void centerLat106_is400() throws Exception {
        expectStatus("{\"name\":\"Sparrow\",\"centerLat\":106,\"centerLon\":105.85}", 400,
                "centerLat must be between -90 and 90");
    }

    @Test
    void centerLatWithoutCenterLon_is400() throws Exception {
        expectStatus("{\"name\":\"Sparrow\",\"centerLat\":21.03,\"centerLon\":null}", 400,
                "Send both centerLat and centerLon or neither");
    }

    @Test
    void size500_is400() throws Exception {
        expectStatus("{\"name\":\"Sparrow\",\"size\":500}", 400, "size must be between 1 and 100");
    }

    // ---- helpers ----

    private static final String SEARCH_URL = "/api/v1/dev/hotels/search";

    private static MockMvc mvc(HotelSearchDevService searchService) {
        HotelDevController controller = new HotelDevController(
                mock(HotelDevService.class), searchService, mock(HotelSeedDevService.class),
                mock(RoomTypeSeedDevService.class));
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new Global_exception())
                .build();
    }

    private static void expectStatus(String body, int status, String errorText) throws Exception {
        var result = mvc(service).perform(post(SEARCH_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(status));
        if (errorText != null) {
            result.andExpect(content().string(containsString(errorText)));
        }
    }

    private static void assertRejected(ReqSearchHotelDTO req, String message) {
        assertThatThrownBy(() -> service.search(req))
                .isInstanceOfSatisfying(ExceptionMessageArrayList.class,
                        e -> assertThat(e.getErrors()).contains(message));
    }

    private static ResSearchHotelDTO search(String name) {
        return service.search(req(name));
    }

    private static ReqSearchHotelDTO req(String name) {
        ReqSearchHotelDTO req = new ReqSearchHotelDTO();
        req.setName(name);
        return req;
    }

    private static ReqSearchHotelDTO hanoiViewport(String name) {
        ReqSearchHotelDTO req = req(name);
        req.setNorth(HN_N);
        req.setSouth(HN_S);
        req.setEast(HN_E);
        req.setWest(HN_W);
        return req;
    }

    private static ReqSearchHotelDTO hcmViewport(String name) {
        ReqSearchHotelDTO req = req(name);
        req.setNorth(HCM_N);
        req.setSouth(HCM_S);
        req.setEast(HCM_E);
        req.setWest(HCM_W);
        return req;
    }

    private static List<String> names(ResSearchHotelDTO res) {
        return res.getItems().stream().map(ResSearchHotelItemDTO::getName).toList();
    }

    private static Province province(String id, String name) {
        Province p = new Province();
        p.setId(id);
        p.setName(name);
        return p;
    }

    private static Ward ward(String id, String name, Province province) {
        Ward w = new Ward();
        w.setId(id);
        w.setName(name);
        w.setProvince(province);
        return w;
    }

    private static HotelsDocuments doc(Long id, String name, Ward ward, String lat, String lon) {
        Hotel h = new Hotel();
        h.setId(id);
        h.setName(name);
        h.setAddress(ward.getName() + ", " + ward.getProvince().getName());
        h.setLatitude(lat);
        h.setLongitude(lon);
        h.setWard(ward);
        return HotelsDocuments.from(h);
    }
}
