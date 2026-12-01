package com.Mini_OTA.rebuild.search;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Hotel search settings, bound from application.properties ("app.search.*").
@Data
@Component
@ConfigurationProperties(prefix = "app.search")
public class SearchProperties {
    // NEARBY results: max distance from the map center, in km.
    private double nearbyRadiusKm = 3;
}
