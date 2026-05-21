package com.example.autotest.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.WebDriver;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CaseExecutionDto;
import com.example.autotest.dto.CaseResultDto;
import com.example.autotest.dto.StepResult;
import com.example.autotest.dto.promotions.Promotion;
import com.example.autotest.dto.promotions.conditions.AbstractCondition;
import com.example.autotest.dto.promotions.conditions.PaymentModeCondition;
import com.example.autotest.dto.promotions.conditions.ProductsCondition;
import com.example.autotest.services.CaseService;
import com.example.autotest.services.ExcelService;
import com.example.autotest.services.StepHandlersService;
import com.example.autotest.services.WebDriverService;
import com.example.autotest.handlers.StepHandler;

@RequiredArgsConstructor
@Component
@Slf4j
public class CaseServiceImpl implements CaseService {

    private final WebDriverService webDriverService;
    private final StepHandlersService stepHandlersService;
    private final SimpMessagingTemplate template;
    private final StepHandler clearCartStepHandler;

    @Override
    public void executeCases(final List<CaseConfig> cases, boolean isNeedToCreateExcel) {
        ArrayList<CaseConfig> caseConfigs = new ArrayList<>(cases);
        caseConfigs.sort(getComparator());
        notifyOperatorForCasesWaiting(caseConfigs);
        Map<String, WebDriver> webDriverMap = new HashMap<>();
        for (CaseConfig caseConfig : caseConfigs) {
            WebDriver webDriver = webDriverMap.get(caseConfig.getView());
            log.info("[{}]: STARTING", caseConfig.getName());
            if (webDriver != null && Boolean.parseBoolean(caseConfig.getClearCookies())) {
                webDriver.quit();
                webDriverMap.remove(caseConfig.getView());
                webDriver = null;
            } else if (webDriver != null){
                clearCartStepHandler.handleStep(webDriver, caseConfig);
            }
            if (webDriver == null) {
                webDriver = webDriverService.getWebDriver(caseConfig.getView(), true);
                // webDriver = webDriverService.getWebDriver(caseConfig.getView(), "registered".equalsIgnoreCase(caseConfig.getCustomerId()));
                webDriverMap.put(caseConfig.getView(), webDriver);
            }
            
            executeCase(caseConfig, webDriver);
        }
        webDriverMap.forEach((key, webDriver) -> {
            if (webDriver != null) {
                webDriver.quit();
            }
        });
    }

    private static Comparator<CaseConfig> getComparator() {
        return Comparator.comparing((CaseConfig caseConfig) -> caseConfig.getMultistore() == null)
                .thenComparing(CaseConfig::getMultistore, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(CaseConfig::getView, (view1, view2) -> {
                    String v1 = StringUtils.defaultIfEmpty(view1, "desktop");
                    String v2 = StringUtils.defaultIfEmpty(view2, "desktop");
                    if ("desktop".equalsIgnoreCase(v1) && "mobile".equalsIgnoreCase(v2)) {
                        return -1;
                    } else if ("mobile".equalsIgnoreCase(v1) && "desktop".equalsIgnoreCase(v2)) {
                        return 1;
                    }
                    return 0;
                });
    }

    @Override
    public void executeCasesMultiThread(List<CaseConfig> caseConfigs, int countOfThread) {
        notifyOperatorForCasesWaiting(caseConfigs);
        ExecutorService executorService = Executors.newFixedThreadPool(countOfThread);
        try {
            for (CaseConfig caseConfig : caseConfigs) {
                executorService.execute(() -> {
                    log.info("[{}]: STARTING", caseConfig.getName());
                    WebDriver webDriver = null;
                    try {
                        webDriver = webDriverService.getWebDriver(caseConfig.getView(), caseConfigs.size() == 1);
                        executeCase(caseConfig, webDriver);
                    } finally {
                        if (webDriver != null) {
                            webDriver.quit();
                        }
                    }
                });
            }
        } finally {
            executorService.shutdown();
        }
    }

    private void notifyOperatorForCasesWaiting(final List<CaseConfig> caseConfigs) {
        caseConfigs.forEach(caseConfig -> {
            CaseExecutionDto executionDto = new CaseExecutionDto(caseConfig.getName(), "Waiting for executor");
            template.convertAndSend("/topic/execution", executionDto);
        });
    }
    
    @Override
    public List<StepResult> executePromotion(final Promotion promotion) {
        WebDriver webDriver = webDriverService.getWebDriver("desktop", true);
        CaseConfig caseConfig = new CaseConfig();
        caseConfig.setPromotion(promotion);
        promotion.getConditions().forEach(condition -> {
            if (condition instanceof PaymentModeCondition paymentModeCondition) {
                caseConfig.setPaymentMode(paymentModeCondition.getPaymentMode());
            }
        });
        caseConfig.setLang("kz_ru");
        caseConfig.setSteps(stepHandlersService.getRequiredStepsForPromotion(promotion));

        return executeCase(caseConfig, webDriver);
    }
    

    @Override
    public List<StepResult> executeCase(final CaseConfig caseConfig, final WebDriver webDriver) {
        List<StepResult> stepResults = new ArrayList<>();
        CaseResultDto caseResultDto = new CaseResultDto();
        caseResultDto.setName(caseConfig.getName());
        try {
            log.info("[{}]: set customer [{}]", caseConfig.getName(), caseConfig.getCustomerId());
            for (StepHandler stepHandler : stepHandlersService.getStepHandlersForCase(caseConfig)) {
                if (Objects.isNull(stepHandler)) {
                    log.info("[{}]: StepHandler is null", caseConfig.getName());
                    StepResult stepResult = new StepResult("UNKNOWN_STEP", caseConfig);
                    stepResult.setSuccess(true);
                    stepResults.add(stepResult);
                    continue;
                }
                log.info("[{}]: ON STEP - [{}]", caseConfig.getName(), stepHandler.getClass().getName());
                CaseExecutionDto caseExecutionDto = new CaseExecutionDto(caseConfig.getName(), stepHandler.getClass().getSimpleName());
                template.convertAndSend("/topic/execution", caseExecutionDto);
                StepResult stepResult = stepHandler.handleStep(webDriver, caseConfig);
                stepResults.add(stepResult);
                if (!stepResult.isSuccess()) {
                    log.error("[{}]: STEP - [{}] FAILED", caseConfig.getName(), stepHandler.getClass().getName());
                    break;
                }
                log.info("[{}]: STEP - [{}] SUCCESS", caseConfig.getName(), stepHandler.getClass().getName());
            }
        } catch (RuntimeException e) {
            log.error("[{}]: Error on case execution, message [{}]", caseConfig.getName(), e.getMessage(), e);
            StepResult stepResult = new StepResult("ERROR", caseConfig);
            stepResult.setSuccess(false);
            stepResult.setValidationResultMap(Map.of("ERROR", e.getMessage()));
            stepResults.add(stepResult);
        }
        boolean isAllResultsSuccess = stepResults.stream().allMatch(StepResult::isSuccess);
        if (isAllResultsSuccess) {
            caseResultDto.setResult("PASSED");
            log.info("[{}]: PASSED", caseConfig.getName());
        } else {
            log.info("[{}]: FAILED", caseConfig.getName());
            caseResultDto.setResult("FAILED");
        }
        if ("registered".equalsIgnoreCase(caseConfig.getCustomerId())) {
            clearCartStepHandler.handleStep(webDriver, caseConfig);
        }
        template.convertAndSend("/topic/cases", caseResultDto);
        caseConfig.getValuesToValidate().clear();
        return stepResults;
    }
}
