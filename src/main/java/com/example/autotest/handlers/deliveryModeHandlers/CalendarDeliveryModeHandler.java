package com.example.autotest.handlers.deliveryModeHandlers;

import static com.example.autotest.util.WebElementUtil.waitClickable;
import static com.example.autotest.util.WebElementUtil.waitForTime;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.handlers.DeliveryModeHandler;

@Component
@Slf4j
public class CalendarDeliveryModeHandler implements DeliveryModeHandler {
    private static final String SLOT_LIST = "//ul[contains(@class, 'slot_list')]//div[contains(@class, 'delivery-dates-date')]";

    @Override
    public boolean handleDeliveryMode(final WebDriver webDriver, final CaseConfig caseConfig, final WebElement element) {
        boolean isDeliveryModeCorrect = false;
        try {
            waitForTime(1000, caseConfig.getName());
            new Actions(webDriver).moveToElement(element);
            WebElement parentElement = element.findElement(By.xpath("./.."));
            if (!parentElement.getAttribute("class").contains("selected-mode")) {
                parentElement.click();
            }
            List<WebElement> elements = webDriver.findElements(By.xpath(SLOT_LIST));
            for (WebElement slot : elements) {
                log.info("[{}]: Available slot [{}]", caseConfig.getName(), slot.getText());
            }
            isDeliveryModeCorrect = true;
        } catch (RuntimeException e) {
            log.error("[{}]:Caught exception when handling delivery mode [{}], Exception: {}", caseConfig.getName(),
                    caseConfig.getDeliveryMode(), e.getMessage(), e);
        }
        return isDeliveryModeCorrect;
    }
}
