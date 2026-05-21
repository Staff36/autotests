package com.example.autotest.services;

import java.util.List;

import org.openqa.selenium.WebDriver;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.dto.promotions.Promotion;

public interface CaseService {
    void executeCases(List<CaseConfig> cases, boolean isNeedToCreateExcel);

    void executeCasesMultiThread(List<CaseConfig> caseConfigs, int countOfThread);

    List<StepResult> executeCase(CaseConfig caseConfig, WebDriver webDriver);

    List<StepResult> executePromotion(final Promotion promotion);
}
