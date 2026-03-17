package com.example.autotest.dto;

import lombok.Data;

@Data
public class KaspiSkuPriceRow {
    String sku;
    String kaspiId;
    Double bestPrice;
    Double ourPrice;
    int ourPosition;
    String comment;
}
