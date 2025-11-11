package com.example.autotest.dto;

import lombok.Data;

@Data
public class AddToCartResponse implements Cloneable {
    private String resultCode;
    private String resultMessage;
    private Long cartCount;
    private String productPickupFlag;

    @Override
    public AddToCartResponse clone() {
        try {
            return (AddToCartResponse) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
