package com.spring_class.dscommerce.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring_class.dscommerce.dto.product.ProductDTO;
import com.spring_class.dscommerce.dto.product.ProductMinDTO;
import com.spring_class.dscommerce.dto.product.ProductRequestDTO;
import com.spring_class.dscommerce.entities.Category;
import com.spring_class.dscommerce.service.ProductService;
import com.spring_class.dscommerce.service.exceptions.ProductNotFoundException;

@WebMvcTest(value = ProductController.class, excludeAutoConfiguration = { SecurityAutoConfiguration.class })
public class ProductControllerTests {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private ProductService service;

        private ProductDTO productDTO;

        private Category category;

        private PageImpl<ProductMinDTO> page;

        private final Long EXISTING_ID = 1L;
        private final Long NON_EXISTING_ID = 2L;

        @Autowired
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                category = new Category("Electronics");
                productDTO = new ProductDTO(EXISTING_ID, "Laptop", "Laptop description", new BigDecimal("1999.9"),
                                "https://example.com/laptop.jpg", Set.of());

                page = new PageImpl<>(List.of(new ProductMinDTO(productDTO.id(), productDTO.name(), productDTO.price(),
                                productDTO.imgUrl())));
        }

        @Test
        void findAllShouldReturnPage() throws Exception {
                doReturn(page).when(service).findAll(isNull(), any(Pageable.class));

                mockMvc.perform(get("/products")
                                .accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content").isArray())
                                .andExpect(jsonPath("$.content.length()").value(1))
                                .andExpect(jsonPath("$.content[0].id").value(productDTO.id()))
                                .andExpect(jsonPath("$.content[0].name").value(productDTO.name()))
                                .andExpect(jsonPath("$.content[0].price").value(productDTO.price()));

                verify(service).findAll(null, PageRequest.of(0, 20));
        }

        @Test
        void findByIdShouldReturnProductWhenIdExists() throws Exception {
                doReturn(productDTO).when(service).findById(EXISTING_ID);

                mockMvc.perform(get("/products/{id}", EXISTING_ID)
                                .accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(EXISTING_ID))
                                .andExpect(jsonPath("$.name").value(productDTO.name()))
                                .andExpect(jsonPath("$.description").value(productDTO.description()))
                                .andExpect(jsonPath("$.price").value(productDTO.price()))
                                .andExpect(jsonPath("$.imgUrl").value(productDTO.imgUrl()));
        }

        @Test
        void findByIdShouldReturnProductNotFoundWhenIdDoesNotExist() throws Exception {
                doThrow(new ProductNotFoundException("Product not found"))
                                .when(service).findById(NON_EXISTING_ID);

                mockMvc.perform(get("/products/{id}", NON_EXISTING_ID)
                                .accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.status").value(404))
                                .andExpect(jsonPath("$.error").value("Product not found"))
                                .andExpect(jsonPath("$.path").value("/products/" + NON_EXISTING_ID));
        }

        @Test
        void updateShouldRejectInvalidFieldsBeforeCallingService() throws Exception {
                ProductRequestDTO requestDTO = new ProductRequestDTO("", "short",
                                new BigDecimal("-1"), "", Set.of());

                mockMvc.perform(put("/products/{id}", EXISTING_ID)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(toJson(requestDTO)))
                                .andExpect(status().isUnprocessableEntity())
                                .andExpect(jsonPath("$.status").value(422))
                                .andExpect(jsonPath("$.errors[*].field", Matchers.hasItems(
                                                "name", "description", "price", "imgUrl", "categories")));

                verifyNoInteractions(service);
        }

        @Test
        void updateShouldReturnNotFoundWhenIdDoesNotExist() throws Exception {
                ProductRequestDTO requestDTO = new ProductRequestDTO(productDTO.name(), productDTO.description(),
                                productDTO.price(), productDTO.imgUrl(), Set.of(category));
                doThrow(new ProductNotFoundException("Product not found"))
                                .when(service).update(eq(NON_EXISTING_ID), any(ProductRequestDTO.class));

                mockMvc.perform(put("/products/{id}", NON_EXISTING_ID)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(toJson(requestDTO)))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.error").value("Product not found"));
        }

        private String toJson(Object value) throws Exception {
                return objectMapper.writeValueAsString(value);
        }
}
