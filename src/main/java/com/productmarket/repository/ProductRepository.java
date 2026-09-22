package com.productmarket.repository;

import com.productmarket.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<ProductEntity, String> {
    List<ProductEntity> findByCategory(String category);
    List<ProductEntity> findByStatus(String status);
    List<ProductEntity> findByStockLessThan(int threshold);
}
