package com.Mini_OTA.rebuild.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ElasticsearchConnectionCheck {

    @Bean
    CommandLineRunner checkElasticsearch(ElasticsearchClient client) {
        return args -> {
            var info = client.info();

            System.out.println(
                    "Connected to Elasticsearch: " + info.version().number()
            );
        };
    }
}
