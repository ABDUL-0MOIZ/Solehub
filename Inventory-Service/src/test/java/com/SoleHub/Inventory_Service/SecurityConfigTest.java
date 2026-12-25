package com.SoleHub.Inventory_Service;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.SoleHub.Inventory_Service.config.InternalServiceTokenValidator;
import com.SoleHub.Inventory_Service.config.SecurityConfig;
import com.SoleHub.Inventory_Service.controller.InventoryController;
import com.SoleHub.Inventory_Service.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InventoryController.class)
@Import({SecurityConfig.class, InternalServiceTokenValidator.class})
@TestPropertySource(properties = "solehub.security.internal-service-token=test-service-token")
class SecurityConfigTest {
    @Autowired MockMvc mvc;
    @MockitoBean InventoryService inventoryService;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void customerCannotCreateInitialStock() throws Exception {
        mvc.perform(post("/api/v1/inventory/stock")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void reservationRequiresPrivateServiceToken() throws Exception {
        mvc.perform(post("/api/v1/inventory/stock/11111111-1111-1111-1111-111111111111/reservations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER")))
                        .contentType("application/json")
                        .content("{\"referenceId\":\"order-test\",\"warehouseCode\":\"KHI-01\",\"quantity\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reservationAcceptsServiceTokenOnlyAfterJwtAuthentication() throws Exception {
        mvc.perform(post("/api/v1/inventory/stock/11111111-1111-1111-1111-111111111111/reservations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER")))
                        .header("X-Internal-Service-Token", "test-service-token")
                        .contentType("application/json")
                        .content("{\"referenceId\":\"order-test\",\"warehouseCode\":\"KHI-01\",\"quantity\":1}"))
                .andExpect(status().isCreated());
    }
}
