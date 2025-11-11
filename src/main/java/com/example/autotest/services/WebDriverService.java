package com.example.autotest.services;

import org.openqa.selenium.WebDriver;

public interface WebDriverService {

    WebDriver getWebDriver(String viewType, boolean requiresOperator);

}
