package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.WebElementUtil.doActionWithRetry;
import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;
import static com.example.autotest.util.WebElementUtil.waitClickable;
import static com.example.autotest.util.WebElementUtil.waitForTime;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.collections4.CollectionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.example.autotest.handlers.AddedServiceHandler;
import com.example.autotest.dto.AddedService;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CaseExecutionDto;
import com.example.autotest.dto.StepResult;
import com.example.autotest.services.ValidationService;

@Slf4j
@Component
public class CartPageStepHandler extends AbstractStepHandler {

    @Value("${target.host}")
    private String host;
    private static final String CART_URL = "/cart";
    private static final String TOTAL_WITHOUT_DISCOUNTS = "//div[.//div[text() = ' Сумма '] and @class = 'cx-summary-row ng-star-inserted']//div[@class='col-4 cx-summary-amount']";
    private static final String TOTAL_WITHOUT_DISCOUNTS_KZ = "//div[.//div[text() = ' Сома '] and @class = 'cx-summary-row ng-star-inserted']//div[@class='col-4 cx-summary-amount']";
    private static final String DISCOUNT = "//div[.//div[text() = ' Общая скидка '] and @class = 'cx-summary-row ng-star-inserted']//div[@class='col-4 cx-summary-amount']";
    private static final String DISCOUNT_KZ = "//div[.//div[text() = ' Жалпы жеңілдік '] and @class = 'cx-summary-row ng-star-inserted']//div[@class='col-4 cx-summary-amount']";
    private static final String TOTAL_PRICE = "//div[contains(@class, 'cart-totals__wrapper')]//div[contains(@class, 'summary-total__amount')]";
    private static final String TOTAL_PRICE_MOBILE = "//div[contains(@class, 'cart-totals__wrapper')]//div[contains(@class, 'sticky-cart-total__ammount')]";
    private static final String NEXT_BTN_DESKTOP = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and not(ancestor::app-sticky-cart-totals-v2)]";
    private static final String NEXT_BTN_MOBILE = "//button[@data-an-tr='cart-to-checkout' and @data-an-la='proceed to checkout' and ancestor::app-sticky-cart-totals-v2]";
    private static final String PATTERN_NUMBERS = "[^0-9.-]";
    private static final String TRADE_IN = "TRADE_IN";
    private static final String TRADE_UP = "TRADE_UP";
    private static final String SAMSUNG_CARE = "SAMSUNG_CARE";
    private static final String INSTALLATION = "INSTALLATION";
    private static final String LOGGED_IN_BTN = "//div[contains(@class, 'loggedInUser')]//button[@data-an-la='login']";
    private static final String RECOMMENDED_PRODUCTS = "//app-product-buy-now//button[@data-an-la='add to cart']";
    private static final String GNB_LEVEL_1 = "//ul[@class='nav-level1-wrapper']//li[contains(@class, 'nav-level1')]";
    private final AddedServiceHandler tradeInCartPageServiceHandler;
    private final AddedServiceHandler samsungCareCartPageServiceHandler;
    private final AddedServiceHandler installationCartPageServiceHandler;
    private final AddedServiceHandler tradeUpCartPageServiceHandler;
    private final SimpMessagingTemplate template;
    
    private Map<String, AddedServiceHandler> addedServiceHandlers;

    public CartPageStepHandler(final ValidationService validationService, final AddedServiceHandler tradeInCartPageServiceHandler,
                               final AddedServiceHandler samsungCareCartPageServiceHandler, final AddedServiceHandler installationCartPageServiceHandler, AddedServiceHandler tradeUpCartPageServiceHandler,
                               final SimpMessagingTemplate template) {
        super(validationService);
        this.tradeInCartPageServiceHandler = tradeInCartPageServiceHandler;
        this.samsungCareCartPageServiceHandler = samsungCareCartPageServiceHandler;
        this.installationCartPageServiceHandler = installationCartPageServiceHandler;
        this.tradeUpCartPageServiceHandler = tradeUpCartPageServiceHandler;
        this.template = template;
    }

    @PostConstruct
    public void init() {
        addedServiceHandlers = new HashMap<>();
        addedServiceHandlers.put(TRADE_IN, tradeInCartPageServiceHandler);
        addedServiceHandlers.put(SAMSUNG_CARE, samsungCareCartPageServiceHandler);
        addedServiceHandlers.put(INSTALLATION, installationCartPageServiceHandler);
        addedServiceHandlers.put(TRADE_UP, tradeUpCartPageServiceHandler);
    }
    

    @Override
    protected void prepareStep(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        getNextStepButton(webDriver, caseConfig);
        waitForTime(1000, caseConfig.getName());
    }

    @Override
    protected void moveToNextStep(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        doActionWithRetry(4, caseConfig, (config) -> {
            WebElement nextStep = getNextStepButton(webDriver, caseConfig);
            new Actions(webDriver).moveToElement(nextStep).perform();
            nextStep.click();
            return true;
        });

    }

    @Override
    protected void afterLoadValidation(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult) {
        String totalWithoutDiscountsPath = caseConfig.getLang().equalsIgnoreCase("kz_kz") ? TOTAL_WITHOUT_DISCOUNTS_KZ : TOTAL_WITHOUT_DISCOUNTS;
        String totalWithoutDiscounts = webDriver.findElement(By.xpath(totalWithoutDiscountsPath)).getText().replaceAll(PATTERN_NUMBERS, "");
        String discountPath = caseConfig.getLang().equalsIgnoreCase("kz_kz") ?  DISCOUNT_KZ : DISCOUNT;
        WebElement discountElement = getElementIfAvailable(webDriver, discountPath, 1, caseConfig.getName());
        String discount = Objects.nonNull(discountElement) ? discountElement.getText().replaceAll(PATTERN_NUMBERS, "") : "0";
        String totalCartPath =  "mobile".equalsIgnoreCase(caseConfig.getView()) ? TOTAL_PRICE_MOBILE : TOTAL_PRICE;
        String totalCart = webDriver.findElement(By.xpath(totalCartPath)).getText().replaceAll(PATTERN_NUMBERS, "");
        caseConfig.getValuesToValidate().put("totalWithoutDiscounts", totalWithoutDiscounts);
        caseConfig.getValuesToValidate().put("discount", discount);
        caseConfig.getValuesToValidate().put("totalCart", totalCart);
        super.afterLoadValidation(webDriver, caseConfig, stepResult);
    }

    @Override
    protected void handleStepInternal(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        if (Objects.nonNull(getElementIfAvailable(webDriver, LOGGED_IN_BTN, 1, caseConfig.getName()))) {
            caseConfig.setCustomerLoggedIn(true);
        }
        for (AddedService addedService : CollectionUtils.emptyIfNull(caseConfig.getAddedServices())) {
            template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "Added service-" + addedService.getType()));
            StepResult addedServiceResult;
            try {
                addedServiceResult = Optional.ofNullable(addedService.getType()).map(type -> addedServiceHandlers.get(type))
                        .map(handler -> handler.handleAddedService(webDriver, caseConfig, addedService))
                        .orElseGet(() -> new StepResult(addedService.getType(), caseConfig));
                if (!addedServiceResult.isSuccess()) {
                    stepResult.setSuccess(false);
                }
            } catch (Exception e) {
                log.error("[{}]: Error on [{}] added service in [{}] step. Message:[{}]", caseConfig.getName(), addedService.getType(), caseConfig.getName(),
                        e.getMessage(), e);
                addedServiceResult = new StepResult(addedService.getType(), caseConfig);
                addedServiceResult.getValidationResultMap()
                        .put("ADDED SERVICE ERROR", "Error on " + addedService.getType() + " message: " + e.getMessage());
                webDriver.get(host + "/" + caseConfig.getLang() + CART_URL);
                getNextStepButton(webDriver, caseConfig);
                stepResult.setSuccess(false);
            }
            stepResult.getValidationResultMap().putAll(addedServiceResult.getValidationResultMap());
        }
    }

    @Override
    protected void beforeNextValidation(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult) {
        List<WebElement> elements = webDriver.findElements(By.xpath(GNB_LEVEL_1));
        if (CollectionUtils.isNotEmpty(elements)) {
            log.info("[{}]: Before next validation: GNB contains [{}] elements", caseConfig.getName(), elements.size());
        } else {
            stepResult.setSuccess(false);
            log.info("[{}]: Before next validation FAILED: GNB contains [{}] elements", caseConfig.getName(), elements.size());
        }
        super.beforeNextValidation(webDriver, caseConfig, stepResult);
    }

    private static WebElement getNextStepButton(final WebDriver webDriver, final CaseConfig caseConfig) {
        WebElement nextStep;
        String nextBtn = "mobile".equalsIgnoreCase(caseConfig.getView()) ? NEXT_BTN_MOBILE : NEXT_BTN_DESKTOP;
        log.info("[{}]: Next BTN [{}]", caseConfig.getName(), nextBtn);
        try {
             nextStep = waitClickable(webDriver, nextBtn);
        } catch (NoSuchElementException e) {
            log.error("[{}]: Element {} not found, trying to find alternative version", caseConfig.getName(),  nextBtn);
            nextBtn = NEXT_BTN_MOBILE.equals(nextBtn) ? NEXT_BTN_DESKTOP : NEXT_BTN_MOBILE;
            nextStep = waitClickable(webDriver, nextBtn);
        }
        return nextStep;
    }

}
