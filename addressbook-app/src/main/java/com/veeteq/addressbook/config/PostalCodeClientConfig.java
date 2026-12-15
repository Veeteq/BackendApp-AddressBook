package com.veeteq.addressbook.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class PostalCodeClientConfig {

    @Bean
    public RestClient postalCodeRestClient(RestClient.Builder builder,
                                           @Value("${application.postal-code.api.base-url}") String baseUrl,
                                           @Value("${application.postal-code.api.connect-timeout}") Duration connectTimeout,
                                           @Value("${application.postal-code.api.read-timeout}") Duration readTimeout) {

        var settings = ClientHttpRequestFactorySettings.defaults().withConnectTimeout(connectTimeout).withReadTimeout(readTimeout);
        var requestFactory = ClientHttpRequestFactoryBuilder
                .detect()
                .build(settings);
        return builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
