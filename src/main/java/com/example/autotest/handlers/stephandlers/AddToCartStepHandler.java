package com.example.autotest.handlers.stephandlers;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.DefaultUriBuilderFactory;

import com.example.autotest.dto.AddToCartResponse;
import com.example.autotest.dto.CartProduct;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.services.ValidationService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class AddToCartStepHandler extends AbstractStepHandler {
    @Value("${target.host}")
    private String host;
    private static final String ADD_TO_CART_URL = "/ng/p4v1/addCart";

    public AddToCartStepHandler(final ValidationService validationService) {
        super(validationService);
    }

    @Override
    protected void handleStepInternal(final WebDriver webDriver, final CaseConfig caseConfig, final StepResult stepResult)
            throws RuntimeException {
        List<CartProduct> productsToCart = caseConfig.getProductsToCart();
        for (CartProduct productDto : productsToCart) {
            String addToCartUrl = buildAddToCartUrl(caseConfig, productDto);
            AddToCartResponse responseDto = addProductToCart(webDriver, addToCartUrl);
            boolean isProductAdded = "SUCCESS".equals(responseDto.getResultMessage());
            if (isProductAdded) {
                stepResult.getValidationResultMap().put(productDto.getSku() + " SUCCESS",
                        "Product [" + productDto.getSku() + "] added to cart. Qty: " + productDto.getQty());
                log.info("[{}]: Product [{}], qty [{}] successfully added", caseConfig.getName(), productDto.getSku(), Long.valueOf(productDto.getQty()));
            } else {
                stepResult.getValidationResultMap().put(productDto.getSku() + " FAILED",
                        "Product [" + productDto.getSku() + "] NOT ADDED to cart. Qty: " + productDto.getQty() + " reason: "
                                + responseDto.getResultMessage());
                log.info("[{}]: Adding product [{}], qty [{}] ERROR", caseConfig.getName(), productDto.getSku(), Long.valueOf(productDto.getQty()));
                stepResult.setSuccess(false);
            }
        }
    }

    private String buildAddToCartUrl(final CaseConfig caseConfig, final CartProduct productDto) {
        String baseUrl;
        if (StringUtils.isBlank(caseConfig.getMultistore())) {
            baseUrl = String.join("/", host, caseConfig.getLang(), ADD_TO_CART_URL);
        } else {
            baseUrl = String.join("/", host, caseConfig.getLang(), "multistore/kzepp", caseConfig.getMultistore(), ADD_TO_CART_URL);
        }
        return new DefaultUriBuilderFactory(baseUrl).builder()
                .queryParam("quantity", Long.valueOf(productDto.getQty()))
                .queryParam("productCode", productDto.getSku()).build()
                .toString();
    }

    @SneakyThrows
    private AddToCartResponse addProductToCart(final WebDriver webDriver, String addToCartUrl) {
        webDriver.get(addToCartUrl);
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(webDriver.findElement(By.xpath("//pre")).getText(), AddToCartResponse.class);
    }

}
