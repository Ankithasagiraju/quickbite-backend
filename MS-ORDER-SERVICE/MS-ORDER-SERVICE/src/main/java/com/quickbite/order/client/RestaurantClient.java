package com.quickbite.order.client;

import com.quickbite.order.dto.MenuItemDto;
import com.quickbite.order.dto.RestaurantDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-restaurant-service")
public interface RestaurantClient {

    @GetMapping("/api/restaurants/{id}")
    RestaurantDto getRestaurantById(@PathVariable("id") Long id);

    @GetMapping("/api/menus/{itemId}")
    MenuItemDto getMenuItemById(@PathVariable("itemId") Long itemId);
}
