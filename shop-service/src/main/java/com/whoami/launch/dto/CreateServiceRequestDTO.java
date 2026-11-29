package com.whoami.launch.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateServiceRequestDTO {

    @NotBlank(message = "Business ID / Shop ID is strictly required")
    private String businessId;

    @NotBlank(message = "Service name is required")
    @Size(min = 2, max = 150, message = "Service name must be between 2 and 150 characters")
    private String name;

    @NotBlank(message = "Thumbnail URL is required")
    private String thumbnailUrl;

    @NotBlank(message = "Video URL is required")
    private String videoUrl;

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Service price is required")
    @PositiveOrZero(message = "Price must be positive or zero")
    private Double price;

    @NotBlank(message = "Duration is required")
    private String duration;

    @NotBlank(message = "Order type is required")
    private String orderType;

    @NotBlank(message = "Suggestion is required")
    private String suggestion;

    @NotBlank(message = "Visibility is required")
    private String visibility;

    @NotBlank(message = "Badges is required")
    private String badges;

    @NotBlank(message = "Category is required")
    private String category;
}
