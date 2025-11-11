package com.example.autotest.services.impl;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.services.StepHandlersService;
import com.example.autotest.handlers.StepHandler;

@RequiredArgsConstructor
@Component
@Slf4j
public class StepHandlersServiceImpl implements StepHandlersService {
    private Map<String, StepHandler> stepHandlersMap;
    private final StepHandler addToCartStepHandler;
    private final StepHandler cartPageStepHandler;
    private final StepHandler checkoutLoginPageStepHandler;
    private final StepHandler checkoutCustomerInfoPageStepHandler;
    private final StepHandler checkoutDeliveryPageStepHandler;
    private final StepHandler checkoutPaymentPageStepHandler;
    private final StepHandler clearCookiesStepHandler;
    private final StepHandler moveToCartStepHandler;
    private final StepHandler clearCartStepHandler;
    private final StepHandler multistoreLoginStepHandler;
    
    @PostConstruct
    public void init() {
        stepHandlersMap = new HashMap<>();
        stepHandlersMap.put("addToCart", addToCartStepHandler);
        stepHandlersMap.put("cart", cartPageStepHandler);
        stepHandlersMap.put("checkoutLogin", checkoutLoginPageStepHandler);
        stepHandlersMap.put("checkoutCustomerInfo", checkoutCustomerInfoPageStepHandler);
        stepHandlersMap.put("checkoutDelivery", checkoutDeliveryPageStepHandler);
        stepHandlersMap.put("checkoutPayment", checkoutPaymentPageStepHandler);
        stepHandlersMap.put("clearCookies", clearCookiesStepHandler);
        stepHandlersMap.put("moveToCart",  moveToCartStepHandler);
        stepHandlersMap.put("clearCart", clearCartStepHandler);
        stepHandlersMap.put("multistoreLogin", multistoreLoginStepHandler);
    }

    @Override
    public List<StepHandler> getStepHandlersForCase(final CaseConfig caseConfig) {
        return caseConfig.getSteps().stream().map(step -> stepHandlersMap.get(step)).toList();
    }
}
