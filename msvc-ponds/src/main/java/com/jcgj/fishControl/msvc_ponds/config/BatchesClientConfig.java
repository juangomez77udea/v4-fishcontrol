package com.jcgj.fishControl.msvc_ponds.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class BatchesClientConfig {

    @Value("${msvc.batches.url}")
    private String batchesUrl;

    @Bean
    public RestClient batchesRestClient() {
        return RestClient.builder()
                .baseUrl(batchesUrl)
                .build();
    }
}
