package com.spring_class.dscommerce.dto.order;

import java.util.List;

import com.spring_class.dscommerce.dto.orderItem.OrderItemRequestDTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record OrderRequestDTO(
        @NotEmpty(message = "The order must have at least one item")
        List<@NotNull(message = "Order item is required") @Valid OrderItemRequestDTO> items) {

}
