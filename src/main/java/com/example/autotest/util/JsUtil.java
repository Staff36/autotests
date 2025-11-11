package com.example.autotest.util;

import static com.example.autotest.util.WebElementUtil.waitForTime;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.openqa.selenium.Alert;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

@Slf4j
public class JsUtil {

    public static void openNewTab(WebDriver driver, String url, boolean switchToNewTab) {
        ((JavascriptExecutor)driver).executeScript("window.open()");
        List<String> tabs = new ArrayList<>(driver.getWindowHandles());
        driver.switchTo().window(tabs.get(tabs.size() - 1));
        driver.get(url);
        if (!switchToNewTab) {
            driver.switchTo().window(tabs.get(tabs.size() - 2));
        }
    }
    
    
    public static boolean displayAlertAndWaitForCustomer(WebDriver webDriver, String message, long timeout, String caseConfigName) {
        JavascriptExecutor js = (JavascriptExecutor) webDriver;
        js.executeScript("alert('" + message + "');");
        Alert alert = new WebDriverWait(webDriver, Duration.of(10, ChronoUnit.SECONDS)).until(ExpectedConditions.alertIsPresent());
        boolean isAlertClosedByCustomer = false;
        for (int i = 0; i < timeout; i++) {
            try {
                alert.getText();
                waitForTime(1000, caseConfigName);
            } catch (NoAlertPresentException e) {
                isAlertClosedByCustomer = true;
                break;
            }
        }
        if (!isAlertClosedByCustomer) {
            alert.accept();
            return false;
        }
        return true;
    }
    
    public static void waitForPageLoaded(WebDriver webDriver, int seconds) {
        new WebDriverWait(webDriver, Duration.of(seconds, ChronoUnit.SECONDS)).until(driver -> isPageLoaded(webDriver));
    }

    private static boolean isPageLoaded(final WebDriver driver) {
        return Optional.ofNullable(driver).filter(JavascriptExecutor.class::isInstance)
                .map(JavascriptExecutor.class::cast)
                .map(jsDriver -> jsDriver.executeScript("return document.readyState"))
                .map(Object::toString)
                .map("complete"::equalsIgnoreCase)
                .orElse(false);
        
    }
}
