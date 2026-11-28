package com.quickbite.restaurant.controller;

import com.quickbite.restaurant.dto.MenuItemRequest;
import com.quickbite.restaurant.dto.MenuItemResponse;
import com.quickbite.restaurant.dto.RestaurantRequest;
import com.quickbite.restaurant.dto.RestaurantResponse;
import com.quickbite.restaurant.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RestaurantController {

    private final RestaurantService restaurantService;

    public RestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @PostMapping("/restaurants")
    public ResponseEntity<RestaurantResponse> createRestaurant(@Valid @RequestBody RestaurantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(restaurantService.createRestaurant(request));
    }

    @GetMapping("/restaurants")
    public ResponseEntity<List<RestaurantResponse>> getRestaurants(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String cuisine,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(restaurantService.getRestaurants(search, cuisine, activeOnly));
    }

    @GetMapping("/restaurants/{id}")
    public ResponseEntity<RestaurantResponse> getRestaurantById(@PathVariable Long id) {
        return ResponseEntity.ok(restaurantService.getRestaurantById(id));
    }

    @GetMapping("/restaurants/owner/{ownerId}")
    public ResponseEntity<List<RestaurantResponse>> getRestaurantsByOwner(@PathVariable Long ownerId) {
        return ResponseEntity.ok(restaurantService.getRestaurantsByOwner(ownerId));
    }

    @PutMapping("/restaurants/{id}")
    public ResponseEntity<RestaurantResponse> updateRestaurant(@PathVariable Long id,
                                                               @Valid @RequestBody RestaurantRequest request) {
        return ResponseEntity.ok(restaurantService.updateRestaurant(id, request));
    }

    @PatchMapping("/restaurants/{id}/status")
    public ResponseEntity<RestaurantResponse> updateRestaurantStatus(@PathVariable Long id,
                                                                     @RequestParam(required = false) Boolean active,
                                                                     @RequestParam(required = false) Boolean open) {
        return ResponseEntity.ok(restaurantService.updateRestaurantStatus(id, active, open));
    }

    @DeleteMapping("/restaurants/{id}")
    public ResponseEntity<Void> deleteRestaurant(@PathVariable Long id) {
        restaurantService.deleteRestaurant(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/restaurants/{restaurantId}/menu")
    public ResponseEntity<MenuItemResponse> addMenuItem(@PathVariable Long restaurantId,
                                                        @Valid @RequestBody MenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(restaurantService.addMenuItem(restaurantId, request));
    }

    @GetMapping("/restaurants/{restaurantId}/menu")
    public ResponseEntity<List<MenuItemResponse>> getRestaurantMenu(
            @PathVariable Long restaurantId,
            @RequestParam(defaultValue = "false") boolean availableOnly) {
        return ResponseEntity.ok(restaurantService.getRestaurantMenu(restaurantId, availableOnly));
    }

    @GetMapping("/menus/{itemId}")
    public ResponseEntity<MenuItemResponse> getMenuItemById(@PathVariable Long itemId) {
        return ResponseEntity.ok(restaurantService.getMenuItemById(itemId));
    }

    @PutMapping("/menus/{itemId}")
    public ResponseEntity<MenuItemResponse> updateMenuItem(@PathVariable Long itemId,
                                                           @Valid @RequestBody MenuItemRequest request) {
        return ResponseEntity.ok(restaurantService.updateMenuItem(itemId, request));
    }

    @PatchMapping("/menus/{itemId}/availability")
    public ResponseEntity<MenuItemResponse> updateMenuItemAvailability(@PathVariable Long itemId,
                                                                       @RequestParam boolean available) {
        return ResponseEntity.ok(restaurantService.updateMenuItemAvailability(itemId, available));
    }

    @DeleteMapping("/menus/{itemId}")
    public ResponseEntity<Void> deleteMenuItem(@PathVariable Long itemId) {
        restaurantService.deleteMenuItem(itemId);
        return ResponseEntity.noContent().build();
    }
}
