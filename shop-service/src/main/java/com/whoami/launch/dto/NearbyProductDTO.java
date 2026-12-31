package com.whoami.launch.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NearbyProductDTO {

    private String productId;
    private String productName;

    private String businessId;

    private Double productPrice;
    private String productDescription;

    private Double distance;

    private List<String> productImages;
    private String imageUrl;

    private String stockStatus;
    private Integer quantity;
    private String visibility;
}
