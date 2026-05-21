package com.example.autotest.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

class CaseConfigTest {

    @Test
    void cloneCopiesMutableCaseCollections() {
        CartProduct product = new CartProduct();
        product.setSku("sku-1");

        AddedService addedService = new AddedService();
        addedService.setType("SAMSUNG_CARE");

        Validation validation = new Validation();
        validation.setField("totalCart");

        CaseConfig original = new CaseConfig();
        original.setProductsToCart(new ArrayList<>(List.of(product)));
        original.setAddedServices(new ArrayList<>(List.of(addedService)));
        original.setSteps(new ArrayList<>(List.of("addToCart")));
        original.setValidations(new ArrayList<>(List.of(validation)));
        original.setValuesToValidate(new HashMap<>());
        original.getValuesToValidate().put("total", "100");

        CaseConfig clone = original.clone();
        clone.getProductsToCart().get(0).setSku("sku-2");
        clone.getAddedServices().get(0).setType("TRADE_IN");
        clone.getSteps().add("cart");
        clone.getValidations().get(0).setField("discount");
        clone.getValuesToValidate().put("discount", "10");

        assertThat(original.getProductsToCart()).extracting(CartProduct::getSku).containsExactly("sku-1");
        assertThat(original.getAddedServices()).extracting(AddedService::getType).containsExactly("SAMSUNG_CARE");
        assertThat(original.getSteps()).containsExactly("addToCart");
        assertThat(original.getValidations()).extracting(Validation::getField).containsExactly("totalCart");
        assertThat(original.getValuesToValidate()).containsEntry("total", "100").doesNotContainKey("discount");
    }
}
