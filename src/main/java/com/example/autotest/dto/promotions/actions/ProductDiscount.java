package com.example.autotest.dto.promotions.actions;

import lombok.Data;

import java.util.List;

import com.example.autotest.dto.promotions.conditions.AbstractCondition;

@Data
public class ProductDiscount extends AbstractAction {
    private List<AbstractCondition> appliedConditions;
        
}
