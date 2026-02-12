package com.example.autotest.handlers.stephandlers;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CaseExecutionDto;
import com.example.autotest.dto.CityDto;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.StepResult;
import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.services.ValidationService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.example.autotest.util.JsUtil.waitForPageLoaded;
import static com.example.autotest.util.WebElementUtil.*;

@Slf4j
@Component
public class CheckoutCustomerInfoPageStepHandler extends AbstractStepHandler {
    private static final String FIRST_NAME = "//input[@name='firstName']";
    private static final String LAST_NAME = "//input[@name='lastName']";
    private static final String PHONE = "//input[@name='phone']";
    private static final String TAX_NUMBER = "//input[@name='personalTaxNumber']";
    private static final String NEXT_BTN = "//button[@data-an-la='customer details:continue to delivery options']";
    public static final String STEP_URL_SUFFIX = "CHECKOUT_STEP_CONTACT_INFO";
    private static final String REGION_LIST = "//mat-select[@name='regionIso']";
    private static final String FILLED_REGION = "//mat-select[@name='regionIso']//span[contains(@class, 'mat-mdc-select-min-line') and contains(text(), '%s')]";
    private static final String TOWN_LIST = "//mat-select[@name='town']";
    private static final String SELECTED_OPTION = "//mat-option[.//span[text()='%s'] and @role='option']";
    private static final String ALL_OPTIONS = "//mat-option[@role='option']";
    private static final String FILLED_TOWN = "//mat-select[@name='town']//span[contains(@class, 'mat-mdc-select-min-line') and contains(text(), '%s')]";
    private static final String STREET = "//input[@name='line1']";
    public static final String SHOULD_DISPLAYED = "SHOULD_DISPLAYED";
    public static final String SHOULD_HIDED = "SHOULD_HIDED";
    private static final String TOWN_LABEL = "//mat-select[@name='town']//span[contains(text(), '%s')]";
    private static final String BACK_DROP = "//div[@class='cdk-overlay-backdrop cdk-overlay-transparent-backdrop cdk-overlay-backdrop-showing']";
    public static final String CITIES_LIST_COLLAPSED = "//mat-select[@name='town' and @aria-expanded='false']";

    private final ApplicationConfigService applicationConfigService;
    private final SimpMessagingTemplate template;
    public CheckoutCustomerInfoPageStepHandler(final ValidationService validationService,
                                               @Qualifier(value = "applicationConfigServiceImpl") final ApplicationConfigService applicationConfigService,
                                               SimpMessagingTemplate template) {
        super(validationService);
        this.applicationConfigService = applicationConfigService;
        this.template = template;
    }

    @Override
    protected void handleStepInternal(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        waitForPageLoaded(webDriver, 5);
        if (caseConfig.isCustomerLoggedIn()) {
            waitForTime(7000, caseConfig.getName());
        }
        if (caseConfig.isCustomerLoggedIn() && !webDriver.getCurrentUrl().contains(STEP_URL_SUFFIX)) {
            log.info("[{}]: Customer logged in, SKIP STEP", caseConfig.getName());
            return;
        }
        final CustomerInfo customer = applicationConfigService.getCustomer(caseConfig.getCustomerId());
        fillElementIfEmpty(FIRST_NAME, customer.getName(), webDriver);
        fillElementIfEmpty(LAST_NAME, customer.getSurname(), webDriver);
        fillElementIfEmpty(PHONE, customer.getPhone(), webDriver);

        fillElementIfEmpty(TAX_NUMBER, customer.getTaxNumber(), webDriver);
        selectRegion(webDriver, caseConfig, customer);
        selectCity(webDriver, customer, caseConfig);
        fillElementIfEmpty(STREET, customer.getStreet(), webDriver);
        fillElementIfEmpty(TAX_NUMBER, customer.getTaxNumber(), webDriver);
        waitClickable(webDriver, NEXT_BTN);
    }

    @Override
    protected void afterLoadValidation(WebDriver webDriver, CaseConfig caseConfig, StepResult stepResult) {
        super.afterLoadValidation(webDriver, caseConfig, stepResult);
        if (caseConfig.isCitiesValidationRequired()) {
            Map<String, List<String>> cityValidationResultMap = validateCities(webDriver, caseConfig);
            log.info("[{}]: Cities validation result: {}", caseConfig.getName(), cityValidationResultMap);
            if (!cityValidationResultMap.get(SHOULD_DISPLAYED).isEmpty() ||
                    !cityValidationResultMap.get(SHOULD_HIDED).isEmpty()) {
                template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "City validation failed"));
                stepResult.setSuccess(false);
            }
        }
    }

    private Map<String, List<String>> validateCities(WebDriver webDriver, CaseConfig caseConfig) {
        List<String> availableCities = new ArrayList<>();
        doActionWithRetry(3, caseConfig, config -> {
            moveAndClick(webDriver, waitClickable(webDriver, REGION_LIST));
            return true;
        });
        int regionsCount = CollectionUtils.emptyIfNull(webDriver.findElements(By.xpath(ALL_OPTIONS))).size();
        String selectedCity = null;
        for (int regionIndex = 0; regionIndex < regionsCount; regionIndex++) {
            selectRegionByIndex(webDriver, caseConfig, regionIndex);
            waitWhileCityListWillBeUpdated(webDriver, caseConfig, selectedCity);
            doActionWithRetry(3, caseConfig, config -> {
                moveAndClick(webDriver, waitClickable(webDriver, TOWN_LIST));
                return true;
            });
            Collection<WebElement> cities = getListOfCities(webDriver, caseConfig);
            if (!cities.isEmpty()) {
                cities.stream()
                        .map(WebElement::getText)
                        .map(String::trim)
                        .filter(StringUtils::isNoneBlank)
                        .forEach(availableCities::add);
                WebElement first = cities.iterator().next();
                selectedCity = first.getText();
                moveAndClick(webDriver, first);
            } else {
                try {
                    WebElement backDrop = getElementIfAvailable(webDriver, BACK_DROP, 200, TimeUnit.MILLISECONDS, caseConfig.getName());
                    if (backDrop != null) {
                        moveAndClick(webDriver, backDrop);
                    }
                } catch (ElementClickInterceptedException e) {
                    log.warn("[{}] Backdrop not found", caseConfig.getName());
                }
            }
        }
        log.info("[{}] Available [{}] cities: {}", caseConfig.getName(), availableCities.size(), availableCities);

        return compareResultWithReference(availableCities, caseConfig);
    }

    private static Collection<WebElement> getListOfCities(WebDriver webDriver, CaseConfig caseConfig) {
        Collection<WebElement> cities = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            cities = getElementsIfAvailable(webDriver, ALL_OPTIONS, 5, TimeUnit.SECONDS, caseConfig.getName());
            if (!cities.isEmpty()) {
                break;
            } else if ( Objects.nonNull(getElementIfAvailable(webDriver, CITIES_LIST_COLLAPSED, 300, TimeUnit.MILLISECONDS, caseConfig.getName()))){
                doActionWithRetry(3, caseConfig, config -> {
                    moveAndClick(webDriver, waitClickable(webDriver, TOWN_LIST));
                    return true;
                });
            }
            waitForTime(1000, caseConfig.getName());
        }
        return cities;
    }

    private static void waitWhileCityListWillBeUpdated(WebDriver webDriver, CaseConfig caseConfig, String selectedCity) {
        if (selectedCity != null) {
            for (int attempt = 0; attempt < 21; attempt++) {
                WebElement city = getElementIfAvailable(webDriver, String.format(TOWN_LABEL, selectedCity), 100, TimeUnit.MILLISECONDS, caseConfig.getName());
                if (city == null) {
                    break;
                }
            }
        }
    }

    private static void selectRegionByIndex(WebDriver webDriver, CaseConfig caseConfig, int regionIndex) {
        doActionWithRetry(3, caseConfig, config -> {
            moveAndClick(webDriver, waitClickable(webDriver, REGION_LIST));
            return true;
        });
        WebElement region = new ArrayList<>(CollectionUtils.emptyIfNull(webDriver.findElements(By.xpath(ALL_OPTIONS)))).get(regionIndex);
        moveAndClick(webDriver, region);
    }

    private Map<String, List<String>> compareResultWithReference(List<String> availableCities, CaseConfig caseConfig) {
        boolean isCaseContainsTradeIn = caseConfig.getAddedServices().stream().anyMatch(added -> "TRADE_IN".equalsIgnoreCase(added.getType()));
        Map<String, List<String>> result = new HashMap<>();
        result.put(SHOULD_DISPLAYED, new ArrayList<>());
        result.put(SHOULD_HIDED, new ArrayList<>());
        Set<String> reference = applicationConfigService.getCities(isCaseContainsTradeIn).stream()
                .map(CityDto::getName)
                .map(name -> name.get(caseConfig.getLang()))
                .filter(StringUtils::isNoneBlank)
                .collect(Collectors.toSet());
        for (String city : availableCities) {
            boolean removed = reference.remove(city);
            if (!removed) {
                result.get(SHOULD_HIDED).add(city);
            }
        }
        result.get(SHOULD_DISPLAYED).addAll(reference);
        return result;
    }

    private static void selectRegion(WebDriver webDriver, CaseConfig caseConfig, CustomerInfo customer) {
        WebElement filledRegion = getElementIfAvailable(webDriver, String.format(FILLED_REGION, customer.getRegion().get(caseConfig.getLang())), 1, caseConfig.getName());
        if (Objects.isNull(filledRegion)) {
            doActionWithRetry(3, caseConfig, config -> {
                moveAndClick(webDriver, waitClickable(webDriver, REGION_LIST));
                return true;
            });
            doActionWithRetry(3, caseConfig, config -> {
                waitForTime(1000, caseConfig.getName());
                WebElement selectedRegion = waitClickable(webDriver,
                        String.format(SELECTED_OPTION, customer.getRegion().get(caseConfig.getLang())));
                moveAndClick(webDriver, selectedRegion);
                return true;
            });

        }
    }

    private static void selectCity(final WebDriver webDriver, final CustomerInfo customer, CaseConfig caseConfig) {
        final String city = customer.getCity().get(caseConfig.getLang());
        final WebElement filledTown = getElementIfAvailable(webDriver, String.format(FILLED_TOWN, city), 1, caseConfig.getName());
        if (Objects.isNull(filledTown)) {
            doActionWithRetry(5, caseConfig, config -> {
                waitForTime(1000, caseConfig.getName());
                moveAndClick(webDriver, waitClickable(webDriver, TOWN_LIST));
                WebElement selectedTown = waitClickable(webDriver, String.format(SELECTED_OPTION, city));
                moveAndClick(webDriver, selectedTown);
                return true;
            });
        }
    }

    @Override
    protected void moveToNextStep(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        if (caseConfig.isCustomerLoggedIn() && !webDriver.getCurrentUrl().contains(STEP_URL_SUFFIX)) {
            return;
        }
        moveAndClick(webDriver, waitClickable(webDriver, NEXT_BTN));
    }

    private void fillElementIfEmpty(String path, String value, WebDriver webDriver) {
        WebElement element = webDriver.findElement(By.xpath(path));
        String currentValue = element.getAttribute("value");
        if (StringUtils.isBlank(currentValue)) {
            element.sendKeys(value);
        }
        element.click();
    }
}
