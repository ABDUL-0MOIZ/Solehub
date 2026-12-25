package com.SoleHub.ProductService;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.SoleHub.ProductService.config.SecurityConfig;
import com.SoleHub.ProductService.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(com.SoleHub.ProductService.controller.ProductController.class)
@Import(SecurityConfig.class)
class SecurityConfigTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProductService productService;
    @MockitoBean JwtDecoder jwtDecoder;

    @Test
    void productReadRequiresValidJwt() throws Exception {
        mvc.perform(get("/api/v1/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotCreateProducts() throws Exception {
        mvc.perform(post("/api/v1/products").with(jwt().authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCanReadProductCatalog() throws Exception {
        when(productService.getAllProducts(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Page.empty());
        mvc.perform(get("/api/v1/products").with(jwt().authorities(new SimpleGrantedAuthority("EMPLOYEE"))))
                .andExpect(status().isOk());
    }

    @Test
    void roleClaimMapsToTheAuthorityNamesUsedByAuthorizationRules() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("test-token")
                .header("alg", "RS256").subject("staff@example.test").claim("role", "ADMIN").build();
        var authentication = new SecurityConfig().roleConverter().convert(jwt);
        org.junit.jupiter.api.Assertions.assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ADMIN")));
    }
}
