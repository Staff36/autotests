package com.example.autotest.dto.promotions.actions;

import lombok.Data;

@Data
public class AbstractAction {
    protected boolean isPercentage;
    private Double value;
}
