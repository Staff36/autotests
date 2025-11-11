package com.example.autotest.handlers.deliveryModeHandlers;

import static com.example.autotest.util.WebElementUtil.waitForTime;

import lombok.extern.slf4j.Slf4j;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.handlers.DeliveryModeHandler;

@Component
@Slf4j
public class ExpressDeliveryModeHandler implements DeliveryModeHandler {

    @Override
    public boolean handleDeliveryMode(WebDriver webDriver, CaseConfig caseConfig, WebElement element) {
        boolean isDeliveryModeCorrect = false;
        try {
            waitForTime(1000, caseConfig.getName());
            new Actions(webDriver).moveToElement(element);
            WebElement parentElement = element.findElement(By.xpath("./.."));
            if (!parentElement.getAttribute("class").contains("selected-mode")) {
                parentElement.click();
            }
            isDeliveryModeCorrect = true;
        } catch (RuntimeException e) {
            log.error("[{}]:Caught exception when handling delivery mode [{}], Exception: {}",caseConfig.getName(), caseConfig.getDeliveryMode(), e.getMessage(), e);
        }
        return isDeliveryModeCorrect;
        
    }
    
}
