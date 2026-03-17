package com.example.autotest.dto;

import lombok.Data;

import java.util.List;

@Data
public class KaspiSkuPriceResponseDto {
    private List<KaspiOfferSkuPriceDto> offers;
}
