
package com.luxeretail.orderservice.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.luxeretail.orderservice.dto.ProductResponse;

@Component
public class ProductClient {

    private final RestClient productRestClient;

    public ProductClient(
        @Qualifier("productRestClient") RestClient productRestClient
) {
    this.productRestClient = productRestClient;
}

    public ProductResponse getProduct(Long productId) {

        return productRestClient.get()
                .uri("/api/products/{id}", productId)
                .retrieve()
                .body(ProductResponse.class);
    }
}
