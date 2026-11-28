package com.quickbite.restaurant.repository;

import com.quickbite.restaurant.entity.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    List<Restaurant> findByOwnerId(Long ownerId);

    @Query("""
            SELECT r FROM Restaurant r
            WHERE (:activeOnly = false OR r.active = true)
              AND (:query IS NULL OR :query = ''
                   OR LOWER(r.name) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(r.cuisineType) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(r.city) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(r.description, '')) LIKE LOWER(CONCAT('%', :query, '%')))
              AND (:cuisine IS NULL OR :cuisine = '' OR LOWER(r.cuisineType) = LOWER(:cuisine))
            ORDER BY r.id DESC
            """)
    List<Restaurant> searchRestaurants(@Param("query") String query,
                                       @Param("cuisine") String cuisine,
                                       @Param("activeOnly") boolean activeOnly);
}
