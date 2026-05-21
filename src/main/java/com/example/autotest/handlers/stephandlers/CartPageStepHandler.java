package com.example.autotest.handlers.stephandlers;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.promotions.Promotion;
import com.example.autotest.dto.promotions.actions.AbstractAction;
import com.example.autotest.dto.promotions.actions.FixedPriceForProducts;
import com.example.autotest.dto.promotions.actions.ProductDiscount;
import com.example.autotest.dto.promotions.conditions.ProductsCondition;
import com.example.autotest.handlers.AddedServiceHandler;
import com.example.autotest.dto.AddedService;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CaseExecutionDto;
import com.example.autotest.dto.StepResult;
import com.example.autotest.services.ValidationService;

import static com.example.autotest.util.WebElementUtil.*;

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
    private static final String GNB_LEVEL_1 = "//ul[@class='nav-level1-wrapper']//li[contains(@class, 'nav-level1')]";
    private static final String PRODUCT_DISCOUNT_CURRENT_PRICE = "//div[@data-modelcode='%s']//span[contains(@class,'price__current')]";
    private static final String PRODUCT_DISCOUNT_DISCOUNT_PRICE = "//div[@data-modelcode='%s']//span[contains(@class,'price__discount')]";
    private final AddedServiceHandler tradeInCartPageServiceHandler;
    private final AddedServiceHandler samsungCareCartPageServiceHandler;
    private final AddedServiceHandler installationCartPageServiceHandler;
    private final AddedServiceHandler tradeUpCartPageServiceHandler;
    private final SimpMessagingTemplate template;

    private Map<String, AddedServiceHandler> addedServiceHandlers;

    public CartPageStepHandler(final ValidationService validationService, final AddedServiceHandler tradeInCartPageServiceHandler,
            final AddedServiceHandler samsungCareCartPageServiceHandler, final AddedServiceHandler installationCartPageServiceHandler,
            AddedServiceHandler tradeUpCartPageServiceHandler, final SimpMessagingTemplate template) {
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
        doActionWithRetry(4, caseConfig, config -> {
            WebElement nextStep = getNextStepButton(webDriver, caseConfig);
            moveAndClick(webDriver, nextStep);
            return true;
        });

    }

    @Override
    protected void afterLoadValidation(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult) {
        String totalWithoutDiscountsPath = caseConfig.getLang().equalsIgnoreCase("kz_kz") ?
                TOTAL_WITHOUT_DISCOUNTS_KZ :
                TOTAL_WITHOUT_DISCOUNTS;
        String totalWithoutDiscounts = webDriver.findElement(By.xpath(totalWithoutDiscountsPath)).getText().replaceAll(PATTERN_NUMBERS, "");
        String discountPath = caseConfig.getLang().equalsIgnoreCase("kz_kz") ? DISCOUNT_KZ : DISCOUNT;
        WebElement discountElement = getElementIfAvailable(webDriver, discountPath, 1, caseConfig.getName());
        String discount = Objects.nonNull(discountElement) ? discountElement.getText().replaceAll(PATTERN_NUMBERS, "") : "0";
        String totalCartPath = "mobile".equalsIgnoreCase(caseConfig.getView()) ? TOTAL_PRICE_MOBILE : TOTAL_PRICE;
        String totalCart = webDriver.findElement(By.xpath(totalCartPath)).getText().replaceAll(PATTERN_NUMBERS, "");
        final Map<String, String> valuesToValidate = caseConfig.getValuesToValidate();
        valuesToValidate.put("totalWithoutDiscounts", totalWithoutDiscounts);
        valuesToValidate.put("discount", discount);
        valuesToValidate.put("totalCart", totalCart);
        if (caseConfig.getPromotion() != null) {
            Promotion promotion = caseConfig.getPromotion();
            final List<String> addedProducts = valuesToValidate.entrySet().stream().filter(entry -> entry.getKey().contains("container_"))
                    .map(Map.Entry::getValue).toList();
            final Map<AbstractAction, Boolean> productActions = promotion.getActions().stream()
                    .filter(action -> action instanceof ProductDiscount || action instanceof FixedPriceForProducts)
                    .collect(Collectors.toMap(a -> a, a -> Boolean.FALSE));
            if (!productActions.isEmpty()) {
                for (String addedProduct : addedProducts) {
                    final Optional<Double> productDiscountPrice = Optional.ofNullable(
                                    getElementIfAvailable(webDriver, String.format(PRODUCT_DISCOUNT_DISCOUNT_PRICE, addedProduct), 1,
                                            caseConfig.getName())).map(WebElement::getText).map(text -> text.replaceAll(PATTERN_NUMBERS, ""))
                            .map(Double::valueOf);
                    final Optional<Double> productCurrentPrice = Optional.ofNullable(
                                    getElementIfAvailable(webDriver, String.format(PRODUCT_DISCOUNT_CURRENT_PRICE, addedProduct), 1,
                                            caseConfig.getName())).map(WebElement::getText).map(text -> text.replaceAll(PATTERN_NUMBERS, ""))
                            .map(Double::valueOf);
                    if (productDiscountPrice.isPresent() && productCurrentPrice.isPresent()) {
                        final Double productDiscount = productDiscountPrice.get();
                        final Double productCurrent = productCurrentPrice.get();
                        final Iterator<Map.Entry<AbstractAction, Boolean>> iterator = productActions.entrySet().iterator();
                        while (iterator.hasNext()) {
                            final Map.Entry<AbstractAction, Boolean> actionEntry = iterator.next();
                            final AbstractAction key = actionEntry.getKey();
                            final Double actionsValue = key.getValue();
                            if (actionEntry.getValue()) {
                                continue;
                            }
                            if (key instanceof FixedPriceForProducts && Double.compare(productCurrent, actionsValue) == 0) {
                                productActions.put(actionEntry.getKey(), Boolean.TRUE);
                                break;
                            } else if (key.isPercentage() && Double.compare(productDiscount * 100 / (productDiscount + productCurrent), actionsValue) == 0) {
                                productActions.put(actionEntry.getKey(), Boolean.TRUE);
                                break;
                            } else if (Double.compare(productDiscount, actionsValue) == 0) {
                                productActions.put(actionEntry.getKey(), Boolean.TRUE);
                                break;
                            }
                        }
                    }
                }
            }
            stepResult.setSuccess(productActions.values().stream().allMatch(Boolean::valueOf));
        }

        super.afterLoadValidation(webDriver, caseConfig, stepResult);
    }

    @Override
    protected void handleStepInternal(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        if (Objects.nonNull(getElementIfAvailable(webDriver, LOGGED_IN_BTN, 1, caseConfig.getName()))) {
            caseConfig.setCustomerLoggedIn(true);
        }
        for (AddedService addedService : CollectionUtils.emptyIfNull(caseConfig.getAddedServices())) {
            template.convertAndSend("/topic/execution",
                    new CaseExecutionDto(caseConfig.getName(), "Added service-" + addedService.getType()));
            StepResult addedServiceResult;
            try {
                addedServiceResult = Optional.ofNullable(addedService.getType()).map(type -> addedServiceHandlers.get(type))
                        .map(handler -> handler.handleAddedService(webDriver, caseConfig, addedService))
                        .orElseGet(() -> new StepResult(addedService.getType(), caseConfig));
                if (!addedServiceResult.isSuccess()) {
                    stepResult.setSuccess(false);
                }
            } catch (Exception e) {
                log.error("[{}]: Error on [{}] added service in [{}] step. Message:[{}]", caseConfig.getName(), addedService.getType(),
                        caseConfig.getName(), e.getMessage(), e);
                addedServiceResult = new StepResult(addedService.getType(), caseConfig);
                addedServiceResult.getValidationResultMap()
                        .put("ADDED SERVICE ERROR", "Error on " + addedService.getType() + " message: " + e.getMessage());
                webDriver.get(host + "/" + caseConfig.getLang() + CART_URL);
                template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "error: " + e.getMessage()));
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
            log.error("[{}]: Element {} not found, trying to find alternative version", caseConfig.getName(), nextBtn);
            nextBtn = NEXT_BTN_MOBILE.equals(nextBtn) ? NEXT_BTN_DESKTOP : NEXT_BTN_MOBILE;
            nextStep = waitClickable(webDriver, nextBtn);
        }
        return nextStep;
    }

}
