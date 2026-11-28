
package com.quickbite.auth.service;

import com.quickbite.auth.dto.*;
import com.quickbite.auth.entity.RevokedToken;
import com.quickbite.auth.entity.Role;
import com.quickbite.auth.entity.RoleName;
import com.quickbite.auth.entity.User;
import com.quickbite.auth.repository.RevokedTokenRepository;
import com.quickbite.auth.repository.RoleRepository;
import com.quickbite.auth.repository.UserRepository;
import com.quickbite.auth.security.JwtUtil;

import io.jsonwebtoken.Claims;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RevokedTokenRepository revokedTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            AuthenticationManager authenticationManager) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
    }

    // REGISTER CUSTOMER
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String normalizedEmail =
                request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        // Public registration always creates CUSTOMER
        RoleName targetRoleName = RoleName.CUSTOMER;

        Role role = roleRepository.findByName(targetRoleName)
                .orElseGet(() -> roleRepository.save(
                        new Role(
                                targetRoleName,
                                "Customer placing food orders"
                        )
                ));

        User user = new User();

        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );
        user.setPhone(request.getPhone());
        user.setAddress(request.getAddress());
        user.setEnabled(true);
        user.setRoles(Set.of(role));

        User savedUser = userRepository.save(user);

        String token = jwtUtil.generateToken(savedUser);

        return new AuthResponse(
                token,
                jwtUtil.getExpirationMs(),
                toUserResponse(savedUser)
        );
    }

    // LOGIN
    public AuthResponse login(LoginRequest request) {

        String normalizedEmail =
                request.getEmail().trim().toLowerCase();

        try {

            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()
                    )
            );

        } catch (DisabledException ex) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is disabled"
            );

        } catch (BadCredentialsException ex) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User not found"
                        )
                );

        String token = jwtUtil.generateToken(user);

        return new AuthResponse(
                token,
                jwtUtil.getExpirationMs(),
                toUserResponse(user)
        );
    }

    // LOGOUT
    @Transactional
    public void logout(String bearerToken) {

        if (bearerToken != null &&
                bearerToken.startsWith("Bearer ")) {

            String token = bearerToken.substring(7);

            if (!revokedTokenRepository.existsByToken(token)) {
                revokedTokenRepository.save(
                        new RevokedToken(token)
                );
            }
        }
    }

    // VALIDATE JWT TOKEN
    public TokenValidationResponse validateToken(String token) {

        if (token == null || token.isBlank()) {

            return new TokenValidationResponse(
                    false, null, null, null,
                    "Token is missing"
            );
        }

        if (revokedTokenRepository.existsByToken(token)) {

            return new TokenValidationResponse(
                    false, null, null, null,
                    "Token has been logged out"
            );
        }

        try {

            Claims claims = jwtUtil.extractAllClaims(token);

            Long userId = claims.get("userId") != null
                    ? ((Number) claims.get("userId")).longValue()
                    : null;

            String role = String.valueOf(
                    claims.get("role")
            );

            return new TokenValidationResponse(
                    true,
                    userId,
                    claims.getSubject(),
                    role,
                    "Token is valid"
            );

        } catch (Exception ex) {

            return new TokenValidationResponse(
                    false, null, null, null,
                    "Invalid or expired token"
            );
        }
    }

    // GET USER PROFILE
    public UserResponse getProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        return toUserResponse(user);
    }

    // UPDATE USER PROFILE
    @Transactional
    public UserResponse updateProfile(
            String email,
            UpdateProfileRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());
        user.setAddress(request.getAddress());

        return toUserResponse(
                userRepository.save(user)
        );
    }

    // GET ALL USERS (ADMIN)
    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::toUserResponse)
                .toList();
    }

    // ENABLE / DISABLE USER (ADMIN)
    @Transactional
    public UserResponse updateUserStatus(
            Long userId,
            boolean enabled) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        user.setEnabled(enabled);

        return toUserResponse(
                userRepository.save(user)
        );
    }

    // DELETE USER (ADMIN)
    @Transactional
    public void deleteUser(Long userId) {

        if (!userRepository.existsById(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found"
            );
        }

        userRepository.deleteById(userId);
    }

    // CONVERT ENTITY TO DTO
    private UserResponse toUserResponse(User user) {

        UserResponse dto = new UserResponse();

        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setAddress(user.getAddress());
        dto.setEnabled(user.isEnabled());

        Set<String> roleNames = user.getRoles()
                .stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());

        dto.setRoles(roleNames);

        dto.setPrimaryRole(
                roleNames.stream()
                        .findFirst()
                        .orElse("CUSTOMER")
        );

        dto.setCreatedAt(user.getCreatedAt());

        return dto;
    }
}
