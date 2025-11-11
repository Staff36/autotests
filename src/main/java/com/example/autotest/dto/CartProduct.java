package com.example.autotest.dto;

import lombok.Data;

@Data
public class CartProduct implements Cloneable {
    private String sku;
    private String qty;
    private String price;
    private String deliveryMode;

    @Override
    public CartProduct clone() {
        try {
            return (CartProduct) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
