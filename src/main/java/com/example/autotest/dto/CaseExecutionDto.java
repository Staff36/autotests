package com.example.autotest.dto;

import lombok.Data;

@Data
public class CaseExecutionDto {
    String name;
    String currentStep;
    String link;

    public CaseExecutionDto(final String name, final String currentStep) {
        this.name = name;
        this.currentStep = currentStep;
    }
    
}
