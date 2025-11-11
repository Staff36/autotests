package com.example.autotest.services.impl;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Component;

import com.example.autotest.services.WebDriverService;

@Component
public class WebDriverServiceImpl implements WebDriverService {

    private static final List<String> COMMON_DRIVER_ATTRIBUTES = List.of("--disable-blink-features=AutomationControlled");

    @Override
    public WebDriver getWebDriver(final String viewType, boolean requiresOperator) {
        ChromeOptions chromeOptions = new ChromeOptions();
        chromeOptions.addArguments(COMMON_DRIVER_ATTRIBUTES);
        if ("mobile".equals(viewType)) {
            chromeOptions.setExperimentalOption("mobileEmulation", Map.of("deviceName", "iPhone 14 Pro Max"));
        } else {
            chromeOptions.addArguments("--start-maximized");
        }
        if (!requiresOperator) {
            chromeOptions.addArguments("headless");
        }
        WebDriver webDriver = new ChromeDriver(chromeOptions);
        webDriver.manage().timeouts().implicitlyWait(1, TimeUnit.MINUTES);
        return webDriver;
    }

}
