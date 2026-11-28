package com.quickbite.restaurant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.restaurant.dto.MenuItemRequest;
import com.quickbite.restaurant.dto.RestaurantRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RestaurantServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createSearchRestaurantAndManageMenu() throws Exception {
        RestaurantRequest restReq = new RestaurantRequest();
        restReq.setOwnerId(10L);
        restReq.setName("Spice Garden");
        restReq.setDescription("Authentic Indian Kitchen");
        restReq.setCuisineType("Indian");
        restReq.setAddress("42 Curry Lane");
        restReq.setCity("Bengaluru");
        restReq.setPhone("9876543210");

        MvcResult created = mockMvc.perform(post("/api/restaurants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(restReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Spice Garden"))
                .andReturn();

        Long restaurantId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        MenuItemRequest itemReq = new MenuItemRequest();
        itemReq.setName("Paneer Butter Masala");
        itemReq.setDescription("Rich tomato gravy with cottage cheese");
        itemReq.setCategory("Main Course");
        itemReq.setPrice(new BigDecimal("14.50"));
        itemReq.setVegetarian(true);
        itemReq.setAvailable(true);

        MvcResult menuCreated = mockMvc.perform(post("/api/restaurants/" + restaurantId + "/menu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Paneer Butter Masala"))
                .andReturn();

        Long menuId = objectMapper.readTree(menuCreated.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/restaurants").param("search", "Spice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Spice Garden"));

        mockMvc.perform(patch("/api/menus/" + menuId + "/availability").param("available", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }
}
