package com.example.autotest.dto;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class StepResult {
    private String stepName;
    private Map<String, String> validationResultMap = new HashMap<>();
    private boolean isSuccess;
    private CaseConfig caseConfig;

    public StepResult(final String stepName, CaseConfig caseConfig) {
        this.stepName = stepName;
        this.caseConfig = caseConfig;
        isSuccess = false;
    }
}
