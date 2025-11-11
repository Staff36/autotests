package com.example.autotest.dto;

import lombok.Data;

import java.util.Map;

@Data
public class CustomerInfo implements Cloneable {
    private String name;
    private String surname;
    private String phone;
    private String email;
    private Map<String, String> region;
    private Map<String, String> city;
    private String street;
    private String taxNumber;
    private String customerType;

    @Override
    public CustomerInfo clone() {
        try {
            return (CustomerInfo) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
