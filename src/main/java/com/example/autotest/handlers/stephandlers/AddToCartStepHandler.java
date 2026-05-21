package com.example.autotest.handlers.stephandlers;

import static com.example.autotest.util.WebElementUtil.getElementIfAvailable;

import com.example.autotest.dto.CaseExecutionDto;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.util.DefaultUriBuilderFactory;

import com.example.autotest.dto.AddToCartResponse;
import com.example.autotest.dto.CartProduct;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.dto.promotions.Promotion;
import com.example.autotest.dto.promotions.conditions.ProductsCondition;
import com.example.autotest.services.ValidationService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class AddToCartStepHandler extends AbstractStepHandler {
    public static final String CART_WS_DTO_URL = "https://p1-smn3-api-cdn.shop.samsung.com/tokocommercewebservices/v2/kz_ru/users/current/carts/current?fields=DEFAULT,potentialProductPromotions,appliedCouponNames,appliedProductPromotions,potentialOrderPromotions,appliedOrderPromotions,entries(totalPrice(formattedValue),product(images(FULL),stock(FULL)),basePrice(formattedValue,value),updateable),totalPrice(formattedValue),totalItems,totalPriceWithTax(formattedValue),totalDiscounts(value,formattedValue),subTotal(formattedValue,%20value),deliveryItemsQuantity,deliveryCost(formattedValue),totalTax(formattedValue,%20value),pickupItemsQuantity,net,appliedVouchers,productDiscounts(FULL),user,saveTime,name,description&lang=ru_KZ&curr=KZT&page=CART_INFO";
    private static final String CART_WS_DTO_SKU = "//CartWsDTO/entries//product/code[text()='%s']";
    @Value("${target.host}")
    private String host;
    private static final String ADD_TO_CART_URL = "/ng/p4v1/addCart";
    private final SimpMessagingTemplate template;

    public AddToCartStepHandler(final ValidationService validationService, SimpMessagingTemplate template) {
        super(validationService);
        this.template = template;
    }

    @Override
    protected void handleStepInternal(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        List<CartProduct> productsToCart = caseConfig.getProductsToCart();
        final Promotion promotion = caseConfig.getPromotion();
        if (CollectionUtils.isEmpty(productsToCart) && promotion != null) {
            final List<ProductsCondition> productsConditions = CollectionUtils.emptyIfNull(promotion.getConditions()).stream()
                    .filter(ProductsCondition.class::isInstance).map(ProductsCondition.class::cast).toList();
            if (CollectionUtils.isEmpty(productsConditions)) {
                throw new RuntimeException(String.format("[%s]: product for Case not foundl", caseConfig.getName()));
            }
            final Map<String, String> result = new HashMap<>();
            for (ProductsCondition productsCondition : productsConditions) {
                webDriver.get(CART_WS_DTO_URL);
                final Optional<String> first = productsCondition.getSkusContainer().stream()
                        .filter(sku -> getElementIfAvailable(webDriver, String.format(CART_WS_DTO_SKU, sku), 100, TimeUnit.MILLISECONDS, caseConfig.getName())
                                != null).findFirst();
                if (first.isEmpty()) {
                    final String addedSku = addProductFromCondition(productsCondition, caseConfig, webDriver);
                    if (!StringUtils.isEmpty(addedSku)) {
                        result.put("container_" + StringUtils.defaultString(productsCondition.getContainerName()), addedSku);
                    }
                } else {
                    result.put("container_" + StringUtils.defaultString(productsCondition.getContainerName()), first.get());
                }
            }
            stepResult.setSuccess(true);
            caseConfig.getValuesToValidate().putAll(result);
        } else if (CollectionUtils.isNotEmpty(productsToCart)) {
            addProductFromCase(webDriver, caseConfig, stepResult, productsToCart);
        }
    }
    
    private String addProductFromCondition(ProductsCondition condition, CaseConfig caseConfig, WebDriver webDriver) {
        final Iterator<String> iterator = condition.getSkusContainer().iterator();
        
        while (iterator.hasNext()) {
            final String sku = iterator.next();
            
            final String addToCartUrl = buildAddToCartUrl(caseConfig, 1L, sku);
            AddToCartResponse responseDto = addProductToCart(webDriver, addToCartUrl);
            boolean isProductAdded = "SUCCESS".equals(responseDto.getResultMessage());
            if (isProductAdded) {
                log.info("[{}]: Product [{}], qty [{}] successfully added", caseConfig.getName(), sku);
                template.convertAndSend("/topic/execution",
                        new CaseExecutionDto(caseConfig.getName(), "product [" + sku + "] added"));
                return sku;
            } else {
                log.info("[{}]: Adding product [{}], qty [{}] ERROR", caseConfig.getName(), sku, 1L);
                template.convertAndSend("/topic/execution",
                        new CaseExecutionDto(caseConfig.getName(), "error: " + responseDto.getResultMessage()));
            }
        }
        throw new IllegalArgumentException("Container doesnt have " +  condition.getContainerName() + " available products");
    }

    private void addProductFromCase(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult,
            final List<CartProduct> productsToCart) {
        for (CartProduct productDto : productsToCart) {
            String addToCartUrl = buildAddToCartUrl(caseConfig, Long.valueOf(productDto.getQty()), productDto.getSku());
            AddToCartResponse responseDto = addProductToCart(webDriver, addToCartUrl);
            boolean isProductAdded = "SUCCESS".equals(responseDto.getResultMessage());
            if (isProductAdded) {
                log.info("[{}]: Product [{}], qty [{}] successfully added", caseConfig.getName(), productDto.getSku(),
                        Long.valueOf(productDto.getQty()));
                template.convertAndSend("/topic/execution", new CaseExecutionDto(caseConfig.getName(), "product added"));
            } else {
                log.error("[{}]: Adding product [{}], qty [{}] ERROR", caseConfig.getName(), productDto.getSku(),
                        Long.valueOf(productDto.getQty()));
                template.convertAndSend("/topic/execution",
                        new CaseExecutionDto(caseConfig.getName(), "error: " + responseDto.getResultMessage()));
                stepResult.setSuccess(false);
            }
        }
    }

    private String buildAddToCartUrl(final CaseConfig caseConfig, final Long qty, final String sku) {
        String baseUrl;
        if (StringUtils.isBlank(caseConfig.getMultistore())) {
            baseUrl = String.join("/", host, caseConfig.getLang(), ADD_TO_CART_URL);
        } else {
            baseUrl = String.join("/", host, caseConfig.getLang(), "multistore/kzepp", caseConfig.getMultistore(), ADD_TO_CART_URL);
        }
        return new DefaultUriBuilderFactory(baseUrl).builder().queryParam("quantity", qty).queryParam("productCode", sku).build()
                .toString();
    }

    @SneakyThrows
    private AddToCartResponse addProductToCart(final WebDriver webDriver, String addToCartUrl) {
        webDriver.get(addToCartUrl);
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(webDriver.findElement(By.xpath("//pre")).getText(), AddToCartResponse.class);
    }

}
