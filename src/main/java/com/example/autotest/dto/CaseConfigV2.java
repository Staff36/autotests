package com.example.autotest.dto;

import lombok.Data;
import org.apache.commons.collections4.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class CaseConfigV2 implements Cloneable {
    private String name;
    private String clearCookies;
    private List<String> customerIds;
    private String paymentMode;
    private List<String> view;
    private String multistore;
    private List<CartProduct> productsToCart;
    private List<AddedService> addedServices;
    private List<String> steps;
    private List<Validation> validations;
    private Map<String, String> valuesToValidate =  new HashMap<>();
    private List<String> lang;
    private String deliveryMode;
    private boolean citiesValidationRequired;
    private boolean isCustomerLoggedIn;

    @Override
    public CaseConfigV2 clone() {
        try {
            final CaseConfigV2 clone = (CaseConfigV2) super.clone();
            clone.productsToCart = new ArrayList<>();
            for (CartProduct product : CollectionUtils.emptyIfNull(this.productsToCart)) {
                clone.productsToCart.add(product.clone());
            }
            clone.addedServices = new ArrayList<>();
            for (AddedService addedService : CollectionUtils.emptyIfNull(addedServices)) {
                clone.addedServices.add(addedService.clone());
            }
            clone.steps = new ArrayList<>(CollectionUtils.emptyIfNull(steps));
            clone.valuesToValidate.putAll(this.valuesToValidate);
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
