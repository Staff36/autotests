package com.example.autotest.dto;

import lombok.Data;

import java.util.List;

@Data
public class PaymentModeInfo implements Cloneable {
    private String name;
    private String min;
    private String max;
    private String discount;
    private List<String> sites;

    @Override
    public PaymentModeInfo clone() {
        try {
            return (PaymentModeInfo) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
