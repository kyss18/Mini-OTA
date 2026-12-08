package com.Mini_OTA.rebuild.service.dev;

import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.Ward;
import com.Mini_OTA.rebuild.repository.ProvinceRepository;
import com.Mini_OTA.rebuild.repository.WardRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Dev-only: create all US states (+ DC) as provinces and their major cities
// as wards, from seed/us-states-cities.json. Ids follow the same scheme as
// docs/seed/california-bay-area.sql: province "US-CA", ward "US-CA-001".
// Idempotent: an existing state is kept, a city whose name already exists in
// its state is skipped, and new ward numbers continue after the highest one.
@Service
@Profile("dev")
public class LocationSeedDevService {
    private static final String SEED_FILE = "seed/us-states-cities.json";

    private final ProvinceRepository provinceRepository;
    private final WardRepository wardRepository;

    public LocationSeedDevService(ProvinceRepository provinceRepository, WardRepository wardRepository) {
        this.provinceRepository = provinceRepository;
        this.wardRepository = wardRepository;
    }

    public record SeedState(String code, String name, List<String> cities) {}

    public record SeedResult(int createdStates, int skippedStates, int createdCities, int skippedCities) {}

    @Transactional(rollbackFor = Exception.class)
    public SeedResult seed() throws IOException {
        List<SeedState> states;
        try (InputStream is = new ClassPathResource(SEED_FILE).getInputStream()) {
            states = new ObjectMapper().readValue(is, new TypeReference<List<SeedState>>() {});
        }

        int createdStates = 0, skippedStates = 0, createdCities = 0, skippedCities = 0;
        for (SeedState s : states) {
            String provinceId = "US-" + s.code();
            Province province = this.provinceRepository.findById(provinceId).orElse(null);
            if (province == null) {
                province = new Province();
                province.setId(provinceId);
                province.setName(s.name());
                province = this.provinceRepository.save(province);
                createdStates++;
            } else {
                skippedStates++;
            }

            List<Ward> existing = this.wardRepository.findByProvinceId(provinceId);
            Set<String> names = new HashSet<>();
            int maxNumber = 0;
            String prefix = provinceId + "-";
            for (Ward w : existing) {
                names.add(w.getName().toLowerCase(Locale.ROOT));
                if (w.getId().startsWith(prefix)) {
                    try {
                        maxNumber = Math.max(maxNumber, Integer.parseInt(w.getId().substring(prefix.length())));
                    } catch (NumberFormatException ignored) {
                        // non-numeric suffix: not part of our numbering
                    }
                }
            }

            List<Ward> toSave = new ArrayList<>();
            for (String city : s.cities()) {
                if (!names.add(city.toLowerCase(Locale.ROOT))) {
                    skippedCities++;
                    continue;
                }
                Ward ward = new Ward();
                ward.setId(String.format("%s%03d", prefix, ++maxNumber));
                ward.setName(city);
                ward.setProvince(province);
                toSave.add(ward);
            }
            this.wardRepository.saveAll(toSave);
            createdCities += toSave.size();
        }
        return new SeedResult(createdStates, skippedStates, createdCities, skippedCities);
    }
}
