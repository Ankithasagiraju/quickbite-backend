package com.quickbite.auth.config;

import com.quickbite.auth.entity.Role;
import com.quickbite.auth.entity.RoleName;
import com.quickbite.auth.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;

    public DataInitializer(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(String... args) {
        seedRole(RoleName.CUSTOMER, "Customer placing food orders");
        seedRole(RoleName.RESTAURANT, "Restaurant owner managing menus and orders");
        seedRole(RoleName.DELIVERY_PARTNER, "Delivery partner fulfilling deliveries");
        seedRole(RoleName.ADMIN, "Platform administrator");
    }

    private void seedRole(RoleName roleName, String description) {
        if (roleRepository.findByName(roleName).isEmpty()) {
            roleRepository.save(new Role(roleName, description));
        }
    }
}
