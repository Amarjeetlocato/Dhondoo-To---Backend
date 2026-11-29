package com.whoami.launch.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateReelRequestDTO {

    @NotBlank(message = "Business ID / Shop ID is strictly required")
    private String businessId;

    @NotBlank(message = "Reel video URL is strictly required")
    private String reelVideo;

    @NotBlank(message = "Reel thumbnail URL is required")
    private String reelThumbnail;

    @NotBlank(message = "Reel description is required")
    private String reelDescription;

    @NotBlank(message = "Reel title is required")
    private String reelTitle;
}
