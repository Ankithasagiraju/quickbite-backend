
package com.quickbite.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.auth.dto.RegisterRequest;
import com.quickbite.auth.dto.LoginRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerLoginValidateAndProfileFlow() throws Exception {

        // 1. REGISTER CUSTOMER
        RegisterRequest register = new RegisterRequest();

        register.setFullName("Alice Customer");
        register.setEmail("alice" + System.currentTimeMillis()
                + "@quickbite.com");
        register.setPassword("secret123");
        register.setPhone("9876543210");
        register.setAddress("123 Main Street");

        String registerResponse = mockMvc.perform(
                post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register))
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.user.email").exists())
                .andExpect(jsonPath("$.user.primaryRole")
                        .value("CUSTOMER"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(registerResponse)
                .get("accessToken")
                .asText();

        // 2. LOGIN
        LoginRequest login = new LoginRequest();

        login.setEmail(register.getEmail());
        login.setPassword("secret123");

        mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists());

        // 3. VALIDATE TOKEN
        mockMvc.perform(
                get("/api/auth/validate")
                        .param("token", token)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));

        // 4. GET USER PROFILE
        mockMvc.perform(
                get("/api/auth/me")
                        .header("Authorization", "Bearer " + token)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value(register.getEmail()))
                .andExpect(jsonPath("$.primaryRole")
                        .value("CUSTOMER"));
    }
}
