package com.example.autotest.dto.promotions.conditions;

import lombok.Data;

@Data
public class CartTotalCondition extends AbstractCondition {
    private Double cartTotal;
}
