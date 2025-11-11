package com.example.autotest.dto;

import lombok.Data;

import java.util.List;

import org.apache.commons.collections4.CollectionUtils;

@Data
public class StepConfig implements Cloneable {
    private String name;
    private List<Validation> validations;

    @Override
    public StepConfig clone() {
        try {
            final StepConfig clone = (StepConfig) super.clone();
            clone.setValidations(CollectionUtils.emptyIfNull(validations).stream().map(Validation::clone).toList());
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
