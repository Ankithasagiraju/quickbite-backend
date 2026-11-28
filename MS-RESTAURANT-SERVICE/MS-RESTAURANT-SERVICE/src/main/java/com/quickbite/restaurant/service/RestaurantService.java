package com.quickbite.restaurant.service;

import com.quickbite.restaurant.dto.MenuItemRequest;
import com.quickbite.restaurant.dto.MenuItemResponse;
import com.quickbite.restaurant.dto.RestaurantRequest;
import com.quickbite.restaurant.dto.RestaurantResponse;
import com.quickbite.restaurant.entity.MenuItem;
import com.quickbite.restaurant.entity.Restaurant;
import com.quickbite.restaurant.repository.MenuItemRepository;
import com.quickbite.restaurant.repository.RestaurantRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;

    public RestaurantService(RestaurantRepository restaurantRepository,
                             MenuItemRepository menuItemRepository) {
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional
    public RestaurantResponse createRestaurant(RestaurantRequest request) {
        Restaurant restaurant = new Restaurant();
        applyRestaurantFields(restaurant, request);
        return toRestaurantResponse(restaurantRepository.save(restaurant));
    }

    public List<RestaurantResponse> getRestaurants(String search, String cuisine, boolean activeOnly) {
        return restaurantRepository.searchRestaurants(search, cuisine, activeOnly)
                .stream()
                .map(this::toRestaurantResponse)
                .toList();
    }

    public RestaurantResponse getRestaurantById(Long id) {
        Restaurant restaurant = findRestaurantOrThrow(id);
        return toRestaurantResponse(restaurant);
    }

    public List<RestaurantResponse> getRestaurantsByOwner(Long ownerId) {
        return restaurantRepository.findByOwnerId(ownerId).stream()
                .map(this::toRestaurantResponse)
                .toList();
    }

    @Transactional
    public RestaurantResponse updateRestaurant(Long id, RestaurantRequest request) {
        Restaurant restaurant = findRestaurantOrThrow(id);
        applyRestaurantFields(restaurant, request);
        return toRestaurantResponse(restaurantRepository.save(restaurant));
    }

    @Transactional
    public RestaurantResponse updateRestaurantStatus(Long id, Boolean active, Boolean open) {
        Restaurant restaurant = findRestaurantOrThrow(id);
        if (active != null) {
            restaurant.setActive(active);
        }
        if (open != null) {
            restaurant.setOpen(open);
        }
        return toRestaurantResponse(restaurantRepository.save(restaurant));
    }

    @Transactional
    public void deleteRestaurant(Long id) {
        Restaurant restaurant = findRestaurantOrThrow(id);
        restaurantRepository.delete(restaurant);
    }

    @Transactional
    public MenuItemResponse addMenuItem(Long restaurantId, MenuItemRequest request) {
        Restaurant restaurant = findRestaurantOrThrow(restaurantId);
        MenuItem item = new MenuItem();
        item.setRestaurant(restaurant);
        applyMenuItemFields(item, request);
        return toMenuItemResponse(menuItemRepository.save(item));
    }

    public List<MenuItemResponse> getRestaurantMenu(Long restaurantId, boolean availableOnly) {
        findRestaurantOrThrow(restaurantId);
        List<MenuItem> items = availableOnly
                ? menuItemRepository.findByRestaurantIdAndAvailableTrueOrderByCategoryAscNameAsc(restaurantId)
                : menuItemRepository.findByRestaurantIdOrderByCategoryAscNameAsc(restaurantId);
        return items.stream().map(this::toMenuItemResponse).toList();
    }

    public MenuItemResponse getMenuItemById(Long itemId) {
        return toMenuItemResponse(findMenuItemOrThrow(itemId));
    }

    @Transactional
    public MenuItemResponse updateMenuItem(Long itemId, MenuItemRequest request) {
        MenuItem item = findMenuItemOrThrow(itemId);
        applyMenuItemFields(item, request);
        return toMenuItemResponse(menuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse updateMenuItemAvailability(Long itemId, boolean available) {
        MenuItem item = findMenuItemOrThrow(itemId);
        item.setAvailable(available);
        return toMenuItemResponse(menuItemRepository.save(item));
    }

    @Transactional
    public void deleteMenuItem(Long itemId) {
        MenuItem item = findMenuItemOrThrow(itemId);
        menuItemRepository.delete(item);
    }

    private Restaurant findRestaurantOrThrow(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found with id: " + id));
    }

    private MenuItem findMenuItemOrThrow(Long itemId) {
        return menuItemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item not found with id: " + itemId));
    }

    private void applyRestaurantFields(Restaurant restaurant, RestaurantRequest request) {
        restaurant.setOwnerId(request.getOwnerId());
        restaurant.setName(request.getName().trim());
        restaurant.setDescription(request.getDescription());
        restaurant.setCuisineType(request.getCuisineType().trim());
        restaurant.setAddress(request.getAddress().trim());
        restaurant.setCity(request.getCity().trim());
        restaurant.setPhone(request.getPhone());
        restaurant.setEmail(request.getEmail());
        restaurant.setImageUrl(request.getImageUrl());
        if (request.getDeliveryTimeMinutes() != null) {
            restaurant.setDeliveryTimeMinutes(request.getDeliveryTimeMinutes());
        }
        if (request.getActive() != null) {
            restaurant.setActive(request.getActive());
        }
        if (request.getOpen() != null) {
            restaurant.setOpen(request.getOpen());
        }
    }

    private void applyMenuItemFields(MenuItem item, MenuItemRequest request) {
        item.setName(request.getName().trim());
        item.setDescription(request.getDescription());
        item.setCategory(request.getCategory().trim());
        item.setPrice(request.getPrice());
        item.setImageUrl(request.getImageUrl());
        item.setVegetarian(request.isVegetarian());
        item.setAvailable(request.isAvailable());
    }

    private RestaurantResponse toRestaurantResponse(Restaurant restaurant) {
        RestaurantResponse dto = new RestaurantResponse();
        dto.setId(restaurant.getId());
        dto.setOwnerId(restaurant.getOwnerId());
        dto.setName(restaurant.getName());
        dto.setDescription(restaurant.getDescription());
        dto.setCuisineType(restaurant.getCuisineType());
        dto.setAddress(restaurant.getAddress());
        dto.setCity(restaurant.getCity());
        dto.setPhone(restaurant.getPhone());
        dto.setEmail(restaurant.getEmail());
        dto.setImageUrl(restaurant.getImageUrl());
        dto.setRating(restaurant.getRating());
        dto.setDeliveryTimeMinutes(restaurant.getDeliveryTimeMinutes());
        dto.setActive(restaurant.isActive());
        dto.setOpen(restaurant.isOpen());
        dto.setCreatedAt(restaurant.getCreatedAt());
        return dto;
    }

    private MenuItemResponse toMenuItemResponse(MenuItem item) {
        MenuItemResponse dto = new MenuItemResponse();
        dto.setId(item.getId());
        dto.setRestaurantId(item.getRestaurant().getId());
        dto.setRestaurantName(item.getRestaurant().getName());
        dto.setName(item.getName());
        dto.setDescription(item.getDescription());
        dto.setCategory(item.getCategory());
        dto.setPrice(item.getPrice());
        dto.setImageUrl(item.getImageUrl());
        dto.setVegetarian(item.isVegetarian());
        dto.setAvailable(item.isAvailable());
        return dto;
    }
}
