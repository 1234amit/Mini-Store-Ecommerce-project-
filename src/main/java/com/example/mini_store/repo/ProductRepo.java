package com.example.mini_store.repo;

import com.example.mini_store.Entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepo extends JpaRepository<Product, Integer> {

    // Load ALL products with their images in one shot

        @Query("select p from Product p left join fetch p.images where p.id = :id")
        Optional<Product> findWithImagesById(@Param("id") int id);

        @Query("select distinct p from Product p left join fetch p.images")
        List<Product> findAllWithImages();


}
