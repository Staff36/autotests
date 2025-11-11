package com.example.autotest.dto;

import lombok.Data;

@Data
public class AddedService implements Cloneable {
    private String type;
    private String entrySku;
    private String serviceSku;
    private String brand;
    private String size;
    private String memory;

    @Override
    public AddedService clone() {
        try {
            return (AddedService) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
