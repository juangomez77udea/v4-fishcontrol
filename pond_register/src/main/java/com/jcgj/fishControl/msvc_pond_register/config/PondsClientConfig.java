package com.jcgj.fishControl.msvc_pond_register.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class PondsClientConfig {

    @Value("${msvc.ponds.url}")
    private String pondsUrl;

    @Bean
    public RestClient pondsRestClient() {
        return RestClient.builder()
                .baseUrl(pondsUrl)
                .build();
    }
}


