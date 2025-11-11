package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.JsUtil.waitForPageLoaded;
import static com.example.autotest.util.WebElementUtil.doActionWithRetry;
import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;
import static com.example.autotest.util.WebElementUtil.waitClickable;
import static com.example.autotest.util.WebElementUtil.waitForTime;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CaseExecutionDto;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.DeliveryModeHandler;
import com.example.autotest.handlers.StepHandler;
import com.example.autotest.services.ApplicationConfigService;

@Slf4j
@Component
@RequiredArgsConstructor
public class CheckoutDeliveryPageStepHandler implements StepHandler {
    private static final String NEXT_BTN = "//button[@data-an-tr='checkout-order-detail' and @data-an-la='delivery option:next']";
    private static final String CONSENT = "//input[@name='termsAndCondition']";
    private static final String CONSENT_REWARDS = "//input[@name='rewardsProgramOptIn']";
    private static final String LABEL_DELIVERY_MODES = "//label[.//input[@type='radio'] and ancestor::div[@data-an-tr='content-feature']]";
    private final SimpMessagingTemplate template;
    private Map<String, DeliveryModeHandler> deliveryModeHandlerMap;
    private final DeliveryModeHandler calendarDeliveryModeHandler;
    private final DeliveryModeHandler expressDeliveryModeHandler;

    @PostConstruct
    public void init() {
        deliveryModeHandlerMap = new HashMap<>();
        deliveryModeHandlerMap.put("kz-pony-express-delivery", expressDeliveryModeHandler);
    }

    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        waitForPageLoaded(webDriver, 5);
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);

        checkConsentTemplate(webDriver, caseConfig, CONSENT);
        checkConsentTemplate(webDriver, caseConfig, CONSENT_REWARDS);
        waitForTime(3000, caseConfig.getName());
        List<WebElement> elements = new WebDriverWait(webDriver, Duration.of(20, ChronoUnit.SECONDS)).until(
                ExpectedConditions.visibilityOfAllElementsLocatedBy(By.xpath(LABEL_DELIVERY_MODES)));

        Map<String, Boolean> resultMap = new HashMap<>();
        for (Map.Entry<String, List<WebElement>> entry : buildDeliveryModesMap(webDriver, elements).entrySet()) {
            String key = entry.getKey();
            log.info("[{}]: Checking delivery group: {}", caseConfig.getName(), key);
            for (WebElement element : elements) {
                String id = element.getAttribute("for");
                String deliveryMode = id.replaceAll("^group[0-9]+", "");
                if (deliveryMode.equals(caseConfig.getDeliveryMode())) {
                    template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "Handling:" + deliveryMode));
                    DeliveryModeHandler handler = deliveryModeHandlerMap.getOrDefault(deliveryMode, calendarDeliveryModeHandler);
                    log.info("[{}]: Delivery mode handler is [{}]", caseConfig.getName(), handler.getClass().getSimpleName());
                    resultMap.put(key, handler.handleDeliveryMode(webDriver, caseConfig, element));
                    break;
                }
            }
        }
        WebElement nextBtn = webDriver.findElement(By.xpath(NEXT_BTN));
        new Actions(webDriver).moveToElement(nextBtn).perform();
        nextBtn.click();
        stepResult.setSuccess(resultMap.values().stream().allMatch(Boolean::valueOf));
        return stepResult;
    }

    private static boolean checkConsentTemplate(final WebDriver webDriver, final CaseConfig caseConfig, final String path) {
        
        WebElement consent = getElementIfAvailable(webDriver, path, 1, caseConfig.getName());
        if (Objects.isNull(consent) || !consent.isDisplayed()) {
            return false;
        }
        boolean success = false;
        for (int i = 0; i < 5; i++) {
            new Actions(webDriver).moveToElement(consent).perform();
            boolean isConsentChecked = consent.getAttribute("class").contains("mdc-checkbox--selected");
            if (!isConsentChecked) {
                try {
                    new Actions(webDriver).moveToElement(consent).perform();
                    consent.click();
                    waitForTime(1000, caseConfig.getName());
                    success = true;
                    break;
                } catch (ElementClickInterceptedException e) {
                    log.warn("[{}]: Element click intercepted, attempt {}, element: {}", caseConfig.getName(), i, path);
                }
            }

        }
         return success;
    }



    private static Map<String, List<WebElement>> buildDeliveryModesMap(final WebDriver webDriver, final List<WebElement> elements) {
        Map<String, List<WebElement>> elementsMap = new HashMap<>();
        for (WebElement element : elements) {
            new Actions(webDriver).moveToElement(element).perform();
            String id = element.getAttribute("for");
            String deliveryMode = id.replaceAll("^group[0-9]+", "");
            String deliveryGroup = id.replaceAll(deliveryMode, "");
            if (elementsMap.containsKey(deliveryGroup)) {
                elementsMap.get(deliveryGroup).add(element);
            } else {
                List<WebElement> elementsForGroup = new ArrayList<>();
                elementsForGroup.add(element);
                elementsMap.put(deliveryGroup, elementsForGroup);
            }
        }
        return elementsMap;
    }

    private void fillElementIfEmpty(String path, String value, WebDriver webDriver) {
        WebElement element = webDriver.findElement(By.xpath(path));
        String currentValue = element.getAttribute("value");
        if (StringUtils.isBlank(currentValue)) {
            element.sendKeys(value);
        }
    }
}
