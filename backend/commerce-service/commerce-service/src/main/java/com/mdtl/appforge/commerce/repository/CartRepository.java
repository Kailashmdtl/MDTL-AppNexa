package com.mdtl.appforge.commerce.repository;

import com.mdtl.appforge.commerce.entity.CartEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CartRepository extends JpaRepository<CartEntity, Long> {

    Optional<CartEntity> findByIdAndAppId(Long id, Long appId);

    /** Drops lines of a deleted product from open carts. */
    @Modifying
    @Query(value = "DELETE FROM commerce_cart_items WHERE product_id = :productId", nativeQuery = true)
    int deleteItemsOfProduct(@Param("productId") Long productId);
}
