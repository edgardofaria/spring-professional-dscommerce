package com.spring_class.dscommerce.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.spring_class.dscommerce.repositories.ProductRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Sql("/sql/products-fixture.sql")
class ProductApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository repository;

    @Test
    void findAllShouldReturnPageWithProductFields() throws Exception {
        mockMvc.perform(get("/products").param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content.length()").value(4))
                .andExpect(jsonPath("$.content[0].id").value(101))
                .andExpect(jsonPath("$.content[0].name").value("Keyboard"))
                .andExpect(jsonPath("$.content[0].price").value(100.0))
                .andExpect(jsonPath("$.content[0].imgUrl").value("https://example.com/keyboard.jpg"))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(4))
                .andExpect(jsonPath("$.page.totalPages").value(1));
    }

    @Test
    void findAllShouldReturnRequestedFirstPage() throws Exception {
        mockMvc.perform(get("/products").param("page", "0").param("size", "2").param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Keyboard"))
                .andExpect(jsonPath("$.content[1].name").value("Laptop Air"))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(4))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void findAllShouldReturnDistinctProductsOnSecondPage() throws Exception {
        mockMvc.perform(get("/products").param("page", "1").param("size", "2").param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Laptop Pro"))
                .andExpect(jsonPath("$.content[1].name").value("Mouse"))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.totalElements").value(4));
    }

    @Test
    void findAllShouldSortByPriceDescending() throws Exception {
        mockMvc.perform(get("/products").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains(
                        "Laptop Pro", "Laptop Air", "Keyboard", "Mouse")));
    }

    @Test
    void findAllShouldFilterByPartialNameIgnoringCase() throws Exception {
        mockMvc.perform(get("/products").param("name", "LaPtOp").param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Laptop Air"))
                .andExpect(jsonPath("$.content[1].name").value("Laptop Pro"))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void findAllShouldReturnEmptyPageWhenNameDoesNotMatch() throws Exception {
        mockMvc.perform(get("/products").param("name", "unmatched-product"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void deleteShouldReturnForbiddenWhenAnonymous() throws Exception {
        mockMvc.perform(delete("/products/101"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteShouldReturnForbiddenWhenClient() throws Exception {
        mockMvc.perform(delete("/products/101")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteShouldRemoveProductWhenAdmin() throws Exception {
        mockMvc.perform(delete("/products/101")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertFalse(repository.existsById(101L));
    }

    @Test
    void deleteShouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        mockMvc.perform(delete("/products/999")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Product not found"))
                .andExpect(jsonPath("$.path").value("/products/999"));
    }

    @Test
    void deleteShouldReturnUnprocessableEntityWhenProductHasOrders() throws Exception {
        mockMvc.perform(delete("/products/103")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("Referential integrity violation"))
                .andExpect(jsonPath("$.path").value("/products/103"));
    }
}
