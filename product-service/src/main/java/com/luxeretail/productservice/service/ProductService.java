
package com.luxeretail.productservice.service;

import com.luxeretail.productservice.dto.ProductRequest;
import com.luxeretail.productservice.dto.ProductResponse;
import com.luxeretail.productservice.entity.Product;
import com.luxeretail.productservice.enums.ProductStatus;
import com.luxeretail.productservice.exception.ResourceNotFoundException;
import com.luxeretail.productservice.repository.ProductRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Create Product
    public ProductResponse createProduct(ProductRequest request) {

        validateFlashSale(request);

        Product product = new Product();

        updateProductFields(product, request);

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    // Get All Products
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {

        return productRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get Product By ID
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {

        Product product = findProduct(id);

        return mapToResponse(product);
    }

    // Update Product
    public ProductResponse updateProduct(Long id, ProductRequest request) {

        validateFlashSale(request);

        Product product = findProduct(id);

        updateProductFields(product, request);

        Product updatedProduct = productRepository.save(product);

        return mapToResponse(updatedProduct);
    }

    // Delete Product
    public void deleteProduct(Long id) {

        Product product = findProduct(id);

        productRepository.delete(product);
    }

    // Get Currently Active Flash Sale Products
    @Transactional(readOnly = true)
    public List<ProductResponse> getActiveFlashSales() {

        List<Product> products =
                productRepository.findActiveFlashSales(
                        ProductStatus.ACTIVE,
                        LocalDateTime.now()
                );

        return products.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Validate Flash Sale Details
    private void validateFlashSale(ProductRequest request) {

        if (request.isFlashSale()) {

            if (request.flashSalePrice() == null ||
                    request.saleStartTime() == null ||
                    request.saleEndTime() == null) {

                throw new IllegalArgumentException(
                        "Flash sale price, start time and end time are required"
                );
            }

            if (request.flashSalePrice().compareTo(request.price()) >= 0) {

                throw new IllegalArgumentException(
                        "Flash sale price must be less than regular price"
                );
            }

            if (!request.saleEndTime().isAfter(request.saleStartTime())) {

                throw new IllegalArgumentException(
                        "Sale end time must be after start time"
                );
            }
        }
    }

    // Set Product Fields
    private void updateProductFields(
            Product product,
            ProductRequest request
    ) {

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setCategory(request.category());
        product.setImageUrl(request.imageUrl());
        product.setStatus(request.status());

        product.setFlashSale(request.isFlashSale());

        if (request.isFlashSale()) {

            product.setFlashSalePrice(request.flashSalePrice());
            product.setSaleStartTime(request.saleStartTime());
            product.setSaleEndTime(request.saleEndTime());

        } else {

            product.setFlashSalePrice(null);
            product.setSaleStartTime(null);
            product.setSaleEndTime(null);
        }
    }

    // Find Product
    private Product findProduct(Long id) {

        return productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + id
                        )
                );
    }

    // Convert Entity to Response DTO
    private ProductResponse mapToResponse(Product product) {

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCategory(),
                product.getImageUrl(),
                product.getStatus(),
                product.isFlashSale(),
                product.getFlashSalePrice(),
                product.getSaleStartTime(),
                product.getSaleEndTime(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
