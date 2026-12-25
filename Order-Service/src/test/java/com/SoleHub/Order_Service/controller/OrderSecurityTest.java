package com.SoleHub.Order_Service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.SoleHub.Order_Service.config.SecurityConfig;
import com.SoleHub.Order_Service.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean OrderService orderService;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void rejectsRequestsWithoutJwt() throws Exception {
        mvc.perform(get("/api/v1/orders/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotListEveryonesOrders() throws Exception {
        mvc.perform(get("/api/v1/orders").with(jwt().authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCanListOrders() throws Exception {
        when(orderService.listAll(any())).thenReturn(Page.empty());
        mvc.perform(get("/api/v1/orders").with(jwt().authorities(new SimpleGrantedAuthority("EMPLOYEE"))))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotFulfillAnOrder() throws Exception {
        mvc.perform(post("/api/v1/orders/11111111-1111-1111-1111-111111111111/fulfill")
                        .with(jwt().authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void roleClaimMapsToTheAuthorityNamesUsedByAuthorizationRules() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("test-token")
                .header("alg", "RS256").subject("customer@example.test").claim("role", "EMPLOYEE").build();
        var authentication = new SecurityConfig().roleConverter().convert(jwt);
        org.junit.jupiter.api.Assertions.assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("EMPLOYEE")));
    }
}
