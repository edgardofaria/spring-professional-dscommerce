package com.spring_class.dscommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import com.spring_class.dscommerce.dto.product.ProductDTO;
import com.spring_class.dscommerce.dto.product.ProductMinDTO;
import com.spring_class.dscommerce.repositories.ProductRepository;
import com.spring_class.dscommerce.service.exceptions.DataBaseIntegrityViolationException;
import com.spring_class.dscommerce.service.exceptions.ProductNotFoundException;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Sql("/sql/products-fixture.sql")
class ProductServiceIntegrationTest {

    @Autowired
    private ProductService service;

    @Autowired
    private ProductRepository repository;

    @Test
    void deleteShouldDeleteResourceWhenIdExists() {
        service.delete(101L);
        assertTrue(repository.findById(101L).isEmpty());
    }

    @Test
    void deleteShouldThrowWhenIdDoesNotExist() {
        var exception = assertThrows(ProductNotFoundException.class, () -> service.delete(999L));
        assertEquals("Product not found", exception.getMessage());
    }

    @Test
    void deleteShouldThrowWhenProductHasOrders() {
        var exception = assertThrows(DataBaseIntegrityViolationException.class, () -> service.delete(103L));
        assertEquals("Referential integrity violation", exception.getMessage());
    }

    @Test
    void findByIdShouldReturnProductWithCategories() {
        ProductDTO result = service.findById(101L);
        assertEquals(101L, result.id());
        assertEquals("Keyboard", result.name());
        assertEquals(1, result.categories().size());
    }

    @Test
    void findByIdShouldThrowWhenIdDoesNotExist() {
        assertThrows(ProductNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void findAllShouldReturnRequestedPageWhenNameIsNull() {
        Page<ProductMinDTO> result = service.findAll(null, PageRequest.of(0, 2, Sort.by("name")));
        assertEquals(4, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertEquals(List.of("Keyboard", "Laptop Air"), result.map(ProductMinDTO::name).getContent());
    }
}
