package com.example.autotest.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections4.CollectionUtils;

import com.example.autotest.dto.promotions.Promotion;

@Data
public class CaseConfig implements Cloneable {
    private String name;
    private String clearCookies;
    private String customerId;
    private String paymentMode;
    private String view;
    private String multistore;
    private List<CartProduct> productsToCart;
    private List<AddedService> addedServices;
    private List<String> steps;
    private List<Validation> validations;
    private Map<String, String> valuesToValidate =  new HashMap<>();
    private String lang;
    private String deliveryMode;
    private boolean citiesValidationRequired;
    private boolean isCustomerLoggedIn;
    private Promotion promotion;
    private Integer retryAttempts;

    @Override
    public CaseConfig clone() {
        try {
            final CaseConfig clone = (CaseConfig) super.clone();
            clone.productsToCart = new ArrayList<>();
            for (CartProduct product : CollectionUtils.emptyIfNull(this.productsToCart)) {
                clone.productsToCart.add(product.clone());
            }
            clone.addedServices = new ArrayList<>();
            for (AddedService addedService : CollectionUtils.emptyIfNull(addedServices)) {
                clone.addedServices.add(addedService.clone());
            }
            clone.steps = new ArrayList<>(CollectionUtils.emptyIfNull(steps));
            clone.validations = new ArrayList<>();
            for (Validation validation : CollectionUtils.emptyIfNull(validations)) {
                clone.validations.add(validation.clone());
            }
            clone.valuesToValidate = new HashMap<>();
            if (this.valuesToValidate != null) {
                clone.valuesToValidate.putAll(this.valuesToValidate);
            }
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
