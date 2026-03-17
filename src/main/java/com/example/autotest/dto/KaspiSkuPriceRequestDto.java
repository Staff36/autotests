package com.example.autotest.dto;

import lombok.Data;

import java.util.List;

@Data
public class KaspiSkuPriceRequestDto {
    private String cityId;
    private int limit;
    private int page;
    private String sortOption;
    private boolean isExcellentMerchant;
    private List<String> zoneId;
    private int installationId;
    private KaspiProductSkuPriceRequestDto product;
}
