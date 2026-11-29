package com.whoami.launch.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateReelRequestDTO {

    @NotBlank(message = "Reel video URL is strictly required")
    private String reelVideo;

    @NotBlank(message = "Reel thumbnail URL is required")
    private String reelThumbnail;

    @NotBlank(message = "Reel description is required")
    private String reelDescription;

    @NotBlank(message = "Reel title is required")
    private String reelTitle;
}
