package com.example.autotest.dto.promotions.conditions;

import lombok.Data;

import java.util.List;

@Data
public class ProductsCondition extends AbstractCondition {
    private List<String> skusContainer;
    private String containerName;
}
