
package com.luxeretail.productservice.repository;

import com.luxeretail.productservice.entity.Product;
import com.luxeretail.productservice.enums.ProductStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
        SELECT p FROM Product p
        WHERE p.isFlashSale = true
        AND p.status = :status
        AND p.saleStartTime <= :now
        AND p.saleEndTime >= :now
    """)
    List<Product> findActiveFlashSales(
            @Param("status") ProductStatus status,
            @Param("now") LocalDateTime now
    );
}
