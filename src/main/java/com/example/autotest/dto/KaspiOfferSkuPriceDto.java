package com.example.autotest.dto;

import lombok.Data;

@Data
public class KaspiOfferSkuPriceDto {
    private String merchantName;
    private String merchantId;
    private String masterSku;
    private String merchantSku;
    private Double price;
    private Double priceMinusBonus;
}
