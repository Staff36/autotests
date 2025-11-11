package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;
import static com.example.autotest.util.WebElementUtil.waitClickable;
import static com.example.autotest.util.WebElementUtil.waitForTime;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.PaymentModeInfo;
import com.example.autotest.dto.StepResult;
import com.example.autotest.handlers.StepHandler;
import com.example.autotest.services.ApplicationConfigService;

@Slf4j
@Component
@RequiredArgsConstructor
public class CheckoutPaymentPageStepHandler implements StepHandler {
    private static final String PAYMENT_MODE_BLOCK = "//mat-expansion-panel-header[.//img[contains(@class, '%s')]]";
    private static final String PAY_BTN = "//button[@appsubmitorderbuttonloader and @data-an-tr='checkout-payment-detail']";
    private static final String PATTERN_NUMBERS = "[^0-9.-]";
    private static final String BOTTOM_SLOT = "BottomSummaryContentSlot";
    private static final String RIGHT_CONTENT_SLOT = "RightContentCheckoutSlot";
    private static final String TOTAL_PRICE = "//cx-page-slot[@position='%s']//div[contains(@class, 'cart-totals__wrapper')]//div[contains(@class, 'summary-total__amount')]";
    private final ApplicationConfigService applicationConfigServiceImpl;

    @SneakyThrows
    @Override
    public StepResult handleStep(final WebDriver webDriver, final CaseConfig caseConfig) {
        StepResult stepResult = new StepResult(this.getClass().getSimpleName(), caseConfig);
        List<PaymentModeInfo> paymentModes = applicationConfigServiceImpl.getPaymentModes();
        log.info("[{}]: PaymentModes: {}", caseConfig.getName(), paymentModes);
        String cartTotal = getCartTotal(webDriver, caseConfig);
        boolean finalResult = true;
        waitForTime(1000, caseConfig.getName());
        for (PaymentModeInfo paymentModeInfo : paymentModes) {
            log.info("[{}]: Validating [{}] payment mode", caseConfig.getName(), paymentModeInfo.getName());
            String resultMessage = validatePaymentMode(paymentModeInfo, cartTotal, webDriver, caseConfig);
            stepResult.getValidationResultMap().put(paymentModeInfo.getName(), resultMessage);
            if (!"SUCCESS".equalsIgnoreCase(resultMessage)) {
                finalResult = false;
            }
            log.info("[{}]: Result for [{}]: {}", caseConfig.getName(), paymentModeInfo.getName(), resultMessage);
        }
        stepResult.setSuccess(finalResult);
        return stepResult;
    }

    private static String getCartTotal(final WebDriver webDriver, CaseConfig caseConfig) {
        log.info("[{}]: Try to get cart total", caseConfig.getName());
        String cartTotalPath = "mobile".equalsIgnoreCase(caseConfig.getView()) ? BOTTOM_SLOT : RIGHT_CONTENT_SLOT;
        cartTotalPath = String.format(TOTAL_PRICE, cartTotalPath);
        WebElement element;
        element = getElementIfAvailable(webDriver, cartTotalPath, 3, caseConfig.getName());
        if (Objects.isNull(element)) {
            log.warn("[{}]: Element in [{}] not found", caseConfig.getName(), cartTotalPath);
            cartTotalPath = "mobile".equalsIgnoreCase(caseConfig.getView()) ? RIGHT_CONTENT_SLOT : BOTTOM_SLOT;
            cartTotalPath = String.format(TOTAL_PRICE, cartTotalPath);
            element = getElementIfAvailable(webDriver, cartTotalPath, 3, caseConfig.getName());
        }
        if (Objects.isNull(element)) {
            log.warn("[{}]: Element in [{}] not found, return 0", caseConfig.getName(), cartTotalPath);
            return "0";
        }
        return element.getText().replaceAll(PATTERN_NUMBERS, "");
    }

    private String validatePaymentMode(final PaymentModeInfo paymentModeInfo, String cartTotal, WebDriver webDriver,
            CaseConfig caseConfig) {
        String min = paymentModeInfo.getMin();
        String max = paymentModeInfo.getMax();
        BigDecimal cartTotalDecimal = Optional.ofNullable(cartTotal).filter(NumberUtils::isDigits).map(NumberUtils::createBigDecimal)
                .filter(decimalTotal -> NumberUtils.isDigits(min) && decimalTotal.compareTo(NumberUtils.createBigDecimal(min)) > 0)
                .filter(decimalTotal -> NumberUtils.isDigits(max) && decimalTotal.compareTo(NumberUtils.createBigDecimal(max)) < 0)
                .orElse(null);
        final String paymentModeBlock = String.format(PAYMENT_MODE_BLOCK, paymentModeInfo.getName());
        WebElement webElement = getElementIfAvailable(webDriver, paymentModeBlock, 10, caseConfig.getName());

        if (cartTotalDecimal == null) {
            return Objects.isNull(webElement) ? "SUCCESS" : "FAILED: Payment mode exist but it not in MIN MAX range ";
        }
        if (Objects.isNull(webElement)) {
            return "FAILED: Payment mode not exist";
        } else if (StringUtils.isNotBlank(paymentModeInfo.getDiscount())) {
            try {
                webElement.click();
            } catch (ElementClickInterceptedException e) {
                log.info("[{}]: Element [{}] click intercepted", caseConfig.getName(), paymentModeBlock);
                new Actions(webDriver).moveToElement(webElement).perform();
                webElement.click();
            }
            waitClickable(webDriver, PAY_BTN);
            waitForTime(2000, caseConfig.getName());
            boolean isPercentageDiscount = paymentModeInfo.getDiscount().contains("%");
            BigDecimal discount = NumberUtils.createBigDecimal(paymentModeInfo.getDiscount().replaceAll(PATTERN_NUMBERS, ""));

            if (isPercentageDiscount) {
                BigDecimal baseValueForDiscount = BigDecimal.valueOf(cartTotalDecimal.doubleValue());
                Map<String, String> valuesToValidate = caseConfig.getValuesToValidate();
                baseValueForDiscount = handleExtraSum(baseValueForDiscount, valuesToValidate.get("samsungCarePrice"));
                discount = baseValueForDiscount.multiply(discount).divide(BigDecimal.valueOf(100), RoundingMode.HALF_DOWN);
                discount = cartTotalDecimal.subtract(discount);
            } else {
                discount = cartTotalDecimal.subtract(discount);
            }

            String targetValue = getCartTotal(webDriver, caseConfig);
            if (!NumberUtils.createBigDecimal(targetValue).setScale(1, RoundingMode.HALF_DOWN).equals(discount.setScale(1, RoundingMode.HALF_DOWN))) {
                String errMsg = "FAILED: Cart total [%s] with discount [%s] for payment mode are not equal to target value [%s]";
                return String.format(errMsg, cartTotal, paymentModeInfo.getDiscount(), targetValue);
            }
        }
        return "SUCCESS";
    }

    private BigDecimal handleExtraSum(BigDecimal discount, String sum) {
        if (StringUtils.isNotBlank(sum)) {
            return discount.subtract(NumberUtils.createBigDecimal(sum));
        }
        return discount;
    }
}
