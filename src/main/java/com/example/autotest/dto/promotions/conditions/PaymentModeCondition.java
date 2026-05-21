package com.example.autotest.dto.promotions.conditions;

import lombok.Data;

@Data
public class PaymentModeCondition extends AbstractCondition {
    private String paymentMode;
}
