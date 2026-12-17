package com.innovation.lombokprg.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class MlClientConfig {

    @Bean
    public RestClient mlRestClient(
            @Value("${mahacare.ml.url:http://localhost:8000}")
            String mlUrl) {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(1500);
        factory.setReadTimeout(4000);

        return RestClient.builder()
                .baseUrl(mlUrl)
                .requestFactory(factory)
                .build();
    }
}