package com.example.autotest.dto.promotions.conditions;

import lombok.Data;

import java.util.List;

@Data
public class VoucherCondition extends AbstractCondition {
    private List<String> voucherCode;
    boolean isCoupon;
}
