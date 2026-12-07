package com.betcore.betting.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;


@Configuration
public class ServiceClientsConfiguration {
    @Bean
    RestClient sportsbookRestClient(RestClient.Builder builder, @Value("${clients.sportsbook-url:http://localhost:8281}") String url) {
        return builder.baseUrl(url).build();
    }
    @Bean
    RestClient walletRestClient(RestClient.Builder builder, @Value("${clients.wallet-url:http://localhost:8282}") String url) {
        return builder.baseUrl(url).build();
    }
}
