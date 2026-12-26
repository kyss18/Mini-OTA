package com.Mini_OTA.rebuild.search;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.search")
public class SearchProperties {
    private double nearbyRadiusKm = 3;
}
