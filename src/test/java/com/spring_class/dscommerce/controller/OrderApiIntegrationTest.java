package com.spring_class.dscommerce.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.spring_class.dscommerce.repositories.OrderRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orders;

    @Test
    void createsOrderAtCatalogPriceAndLetsOwnerReadIt() throws Exception {
        String location = createOrder("""
                {"items":[{"productId":1,"quantity":2}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("WAITING_PAYMENT"))
                .andExpect(jsonPath("$.items[0].price").value(8999.99))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.total").value(17999.98))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location).with(client()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].productId").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"items\":[]}",
            "{\"items\":[null]}",
            "{\"items\":[{\"quantity\":2}]}",
            "{\"items\":[{\"productId\":0,\"quantity\":2}]}",
            "{\"items\":[{\"productId\":1}]}",
            "{\"items\":[{\"productId\":1,\"quantity\":0}]}"
    })
    void rejectsInvalidItemsWithoutCreatingOrder(String body) throws Exception {
        long count = orders.count();

        createOrder(body)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].field").exists());

        assertEquals(count, orders.count());
    }

    @Test
    void rejectsRepeatedProductWithoutCreatingOrder() throws Exception {
        long count = orders.count();

        createOrder("""
                {"items":[{"productId":1,"quantity":1},{"productId":1,"quantity":2}]}
                """)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("Product 1 appears more than once"));

        assertEquals(count, orders.count());
    }

    @Test
    void returnsNotFoundWhenAnyProductIsMissing() throws Exception {
        long count = orders.count();

        createOrder("""
                {"items":[{"productId":1,"quantity":1},{"productId":999999,"quantity":1}]}
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Product not found: 999999"));

        assertEquals(count, orders.count());
    }

    private ResultActions createOrder(String body) throws Exception {
        return mockMvc.perform(post("/orders").with(client())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private RequestPostProcessor client() {
        return jwt().jwt(token -> token.claim("username", "johndoe@gmail.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }
}
