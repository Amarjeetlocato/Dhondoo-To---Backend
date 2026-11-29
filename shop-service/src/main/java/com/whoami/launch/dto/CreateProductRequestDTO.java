package com.whoami.launch.dto;

import java.util.List;
import com.whoami.launch.enums.ProductVisibility;
import com.whoami.launch.enums.StockStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateProductRequestDTO {

    @NotBlank(message = "Business ID / Shop ID is strictly required")
    private String businessId;

    @NotBlank(message = "Product name is required")
    @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
    private String name;

    @NotEmpty(message = "At least one product image is required")
    @Size(min = 1, max = 4, message = "Maximum 4 product images are allowed")
    private List<@NotBlank(message = "Image URL must not be blank") String> images;

    @NotBlank(message = "Product description is required")
    private String description;

    @NotNull(message = "Product price is required")
    @PositiveOrZero(message = "Price must be positive or zero")
    private Double price;

    @NotNull(message = "Product quantity is required")
    @PositiveOrZero(message = "Quantity must be positive or zero")
    private Integer quantity;

    @NotNull(message = "Stock status is required")
    private StockStatus stock;

    @NotBlank(message = "Quality is required")
    private String quality;

    @NotBlank(message = "Order type is required")
    private String orderType;

    @NotNull(message = "Visibility is required")
    private ProductVisibility visibility;

    @NotBlank(message = "Badges is required")
    private String badges;

    @NotBlank(message = "Category is required")
    private String category;
}
