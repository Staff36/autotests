package com.example.autotest.dto;

import lombok.Data;

@Data
public class Validation implements Cloneable {
    private String name;
    private String field;
    private String expectedValue;
    private Operation operation;
    private ExecutionPoint executionPoint;
    private String caseConfig;
    private String step;

    @Override
    public Validation clone() {
        try {
            return (Validation) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
