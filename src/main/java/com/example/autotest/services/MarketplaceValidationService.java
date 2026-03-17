package com.example.autotest.services;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

import com.example.autotest.dto.KaspiSkuPriceRow;

public interface MarketplaceValidationService {
    Map<String, String> getProductsCountInMarketplaces();
    List<KaspiSkuPriceRow> getKaspiSkuPriceResponseDto(Map<String, String> products);
    List<KaspiSkuPriceRow> getKaspiSkuPriceResponseDto(InputStream inputStream);
}
