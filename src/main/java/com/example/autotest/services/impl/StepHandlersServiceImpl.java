package com.example.autotest.services.impl;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.promotions.Promotion;
import com.example.autotest.dto.promotions.conditions.BaseSiteCondition;
import com.example.autotest.dto.promotions.conditions.CartTotalCondition;
import com.example.autotest.dto.promotions.conditions.CategoriesCondition;
import com.example.autotest.dto.promotions.conditions.PaymentModeCondition;
import com.example.autotest.dto.promotions.conditions.ProductsCondition;
import com.example.autotest.dto.promotions.conditions.VoucherCondition;
import com.example.autotest.services.StepHandlersService;
import com.example.autotest.handlers.StepHandler;

@RequiredArgsConstructor
@Component
@Slf4j
public class StepHandlersServiceImpl implements StepHandlersService {
    private Map<String, StepHandler> stepHandlersMap;
    private Map<Class, String> conditionHandlersMap;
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
        stepHandlersMap.put("multistoreLogin", multistoreLoginStepHandler);
        stepHandlersMap.put("addToCart", addToCartStepHandler);
        stepHandlersMap.put("moveToCart",  moveToCartStepHandler);
        stepHandlersMap.put("cart", cartPageStepHandler);
        stepHandlersMap.put("checkoutLogin", checkoutLoginPageStepHandler);
        stepHandlersMap.put("checkoutCustomerInfo", checkoutCustomerInfoPageStepHandler);
        stepHandlersMap.put("checkoutDelivery", checkoutDeliveryPageStepHandler);
        stepHandlersMap.put("checkoutPayment", checkoutPaymentPageStepHandler);
        stepHandlersMap.put("clearCookies", clearCookiesStepHandler);
        stepHandlersMap.put("clearCart", clearCartStepHandler);
        
        conditionHandlersMap = new HashMap<>();
        conditionHandlersMap.put(BaseSiteCondition.class, "cart");
        conditionHandlersMap.put(CartTotalCondition.class, "cart");
        conditionHandlersMap.put(CategoriesCondition.class, "cart");
        conditionHandlersMap.put(PaymentModeCondition.class, "checkoutPayment");
        conditionHandlersMap.put(ProductsCondition.class, "cart");
        conditionHandlersMap.put(VoucherCondition.class, "cart");
        
        
    }

    @Override
    public List<StepHandler> getStepHandlersForCase(final CaseConfig caseConfig) {
        return caseConfig.getSteps().stream().map(step -> stepHandlersMap.get(step)).toList();
    }
    
    public List<String> getRequiredStepsForPromotion(Promotion promotion) {
        final List<String> requiredSteps = promotion.getConditions().stream().map(condition -> conditionHandlersMap.get(condition.getClass()))
                .toList();
        List<String> stepHandlers = new ArrayList<>();
        if (promotion.getSite() != null && !"kz".equalsIgnoreCase(promotion.getSite()) ) {
            stepHandlers.add("multistoreLogin");
        }
        if (requiredSteps.contains("checkoutCustomerInfo")) {
            stepHandlers.addAll(List.of("addToCart", "moveToCart", "cart", "checkoutLogin", "checkoutCustomerInfo", "checkoutDelivery", "checkoutPayment"));
        } else if (requiredSteps.contains("checkoutPayment")) {
            stepHandlers.addAll(List.of("addToCart", "moveToCart", "cart", "checkoutLogin", "checkoutCustomerInfo"));
        } else if (requiredSteps.contains("cart")) {
            stepHandlers.addAll(List.of("addToCart", "moveToCart", "cart"));
        }
        stepHandlers.add("clearCart");
        return stepHandlers;
    }
}
