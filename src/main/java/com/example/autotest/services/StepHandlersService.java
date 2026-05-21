package com.example.autotest.services;

import java.util.List;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.promotions.Promotion;
import com.example.autotest.handlers.StepHandler;

public interface StepHandlersService {
    
    List<StepHandler> getStepHandlersForCase(CaseConfig caseConfig);
    List<String> getRequiredStepsForPromotion(Promotion promotion);
}
