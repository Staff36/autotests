package com.example.autotest.dto.promotions.conditions;

import lombok.Data;

@Data
public abstract class AbstractCondition {
    protected ConditionType type;
}
