package com.example.autotest.util;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.ListUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.example.autotest.dto.CaseConfig;

@Slf4j
public class WebElementUtil {

    private WebElementUtil() {
    }

    public static WebElement waitClickable(final WebDriver webDriver, final String xPath) {
        return waitClickable(webDriver, xPath, 20);
    }

    public static WebElement waitClickable(final WebDriver webDriver, final WebElement webElement) {
        return waitClickable(webDriver, webElement, 20);
    }

    public static WebElement waitClickable(final WebDriver webDriver, final String xPath, final long timeout) {
        return new WebDriverWait(webDriver, Duration.of(timeout, ChronoUnit.SECONDS)).until(
                ExpectedConditions.elementToBeClickable(By.xpath(xPath)));
    }

    public static WebElement waitClickable(final WebDriver webDriver, final WebElement webElement, final long timeout) {
        return new WebDriverWait(webDriver, Duration.of(timeout, ChronoUnit.SECONDS)).until(
                ExpectedConditions.elementToBeClickable(webElement));
    }

    public static WebElement getElementIfAvailable(final WebDriver webDriver, String path, long timeout, String configName) {
        return getElementIfAvailable(webDriver, path, timeout, TimeUnit.SECONDS, configName);
    }

    public static WebElement getElementIfAvailable(final WebDriver webDriver, String path, long timeout, TimeUnit timeUnit, String configName) {
        Duration currentTimeout = webDriver.manage().timeouts().getImplicitWaitTimeout();
        try {
            webDriver.manage().timeouts().implicitlyWait(timeout, timeUnit);
            WebElement webElement = webDriver.findElement(By.xpath(path));
            log.info("[{}]: Element [{}] found", configName, path);
            return webElement;
        } catch (NoSuchElementException e) {
            log.info("[{}]: Element [{}] not found", configName, path);
            return null;
        } finally {
            webDriver.manage().timeouts().implicitlyWait(currentTimeout);
        }
    }

    public static List<WebElement> getElementsIfAvailable(final WebDriver webDriver, String path, long timeout, TimeUnit timeUnit, String configName) {
        Duration currentTimeout = webDriver.manage().timeouts().getImplicitWaitTimeout();
        try {
            webDriver.manage().timeouts().implicitlyWait(timeout, timeUnit);
            List<WebElement> elements = ListUtils.emptyIfNull(webDriver.findElements(By.xpath(path)));
            log.info("[{}]: [{}] Elements found for [{}]", configName, elements.size(), path);
            return elements;
        } catch (NoSuchElementException e) {
            log.info("[{}]: Elements for [{}] not found", configName, path);
            return Collections.emptyList();
        } finally {
            webDriver.manage().timeouts().implicitlyWait(currentTimeout);
        }
    }

    public static void waitForTime(long time, String configName) {
        log.info("[{}]: Wait for {} millis", configName, time);
        try {
            Thread.sleep(time);
        } catch (InterruptedException e) {
            log.error("[{}]: Sleep interrupted, continuing step", configName);
            Thread.currentThread().interrupt();
        }
    }

    public static void moveAndClick(WebDriver webDriver, WebElement webElement) {
        new Actions(webDriver).moveToElement(webElement).perform();
        webElement.click();
    }

    public static boolean doActionWithRetry(int count, CaseConfig caseConfig, Predicate<CaseConfig> predicate) {
        boolean result = false;
        for (int i = 0; i < count; i++) {
            try {
                return predicate.test(caseConfig);
            } catch (ElementClickInterceptedException | StaleElementReferenceException e) {
                log.warn("[{}] Caught Exception, attempt [{}] of [{}]", caseConfig.getName(), i, count);
                waitForTime(500, caseConfig.getName());
            }
        }
        return result;
    }
}
