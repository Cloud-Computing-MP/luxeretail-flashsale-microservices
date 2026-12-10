
package com.luxeretail.orderservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient productRestClient(
            @Value("${services.product.url}") String productUrl
    ) {
        return RestClient.builder()
                .baseUrl(productUrl)
                .build();
    }

    @Bean
    public RestClient inventoryRestClient(
            @Value("${services.inventory.url}") String inventoryUrl
    ) {
        return RestClient.builder()
                .baseUrl(inventoryUrl)
                .build();
    }
}
