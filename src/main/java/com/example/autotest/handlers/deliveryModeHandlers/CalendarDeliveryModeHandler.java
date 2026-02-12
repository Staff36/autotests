package com.example.autotest.handlers.deliveryModeHandlers;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.collections4.CollectionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.handlers.DeliveryModeHandler;

import static com.example.autotest.util.WebElementUtil.*;

@Component
@Slf4j
public class CalendarDeliveryModeHandler implements DeliveryModeHandler {
    private static final String SLOT_LIST = "//ul[contains(@class, 'slot_list')]//div[contains(@class, 'delivery-dates-date')]";
    public static final String NEXT_BTN = "//button[@data-an-tr='checkout-order-detail' and @data-an-la='delivery option:next']";
    public static final String DELIVERY_MODE_ELEMENT = "//label[.//input[@type='radio' abd ends-with(@for, '%s')] and ancestor::div[@data-an-tr='content-feature']]";

    @Override
    public boolean handleDeliveryMode(final WebDriver webDriver, final CaseConfig caseConfig, final WebElement element) {
        boolean isDeliveryModeCorrect = false;
        final String deliveryMode = caseConfig.getDeliveryMode();
        WebElement selectedElement = element;
        try {
            waitForTime(1000, caseConfig.getName());
            try {
                new Actions(webDriver).moveToElement(selectedElement);
            } catch (StaleElementReferenceException e) {
                selectedElement = webDriver.findElement(By.xpath(String.format(DELIVERY_MODE_ELEMENT, caseConfig.getDeliveryMode())));
                new Actions(webDriver).moveToElement(selectedElement);
            }
            WebElement parentElement = selectedElement.findElement(By.xpath("./.."));
            if (!parentElement.getAttribute("class").contains("selected-mode")) {
                parentElement.click();
            }
            List<WebElement> elements = webDriver.findElements(By.xpath(SLOT_LIST));
            for (WebElement slot : elements) {
                log.info("[{}]: Available slot [{}]", caseConfig.getName(), slot.getText());
            }
            WebElement nextBtn = getElementIfAvailable(webDriver, NEXT_BTN, 2, caseConfig.getName());
            if (Objects.isNull(nextBtn) || !nextBtn.isEnabled()) {
                moveAndClick(webDriver, selectedElement);
                waitForTime(500, caseConfig.getName());
                Optional.ofNullable(webDriver.findElements(By.xpath(SLOT_LIST)))
                        .filter(CollectionUtils::isNotEmpty)
                        .map(list -> list.get(0))
                        .ifPresent(slot -> moveAndClick(webDriver, slot));
            }
            isDeliveryModeCorrect = true;
        } catch (RuntimeException e) {
            log.error("[{}]:Caught exception when handling delivery mode [{}], Exception: {}", caseConfig.getName(), deliveryMode, e.getMessage(), e);
        }
        return isDeliveryModeCorrect;
    }
}
