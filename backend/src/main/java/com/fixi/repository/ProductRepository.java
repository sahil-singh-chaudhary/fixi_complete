package com.fixi.repository;

import com.fixi.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByActiveTrueOrderByNameEnAsc();
    List<Product> findByCategoryIdAndActiveTrueOrderByNameEnAsc(Long categoryId);
}
