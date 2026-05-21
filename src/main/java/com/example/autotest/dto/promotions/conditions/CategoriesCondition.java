package com.example.autotest.dto.promotions.conditions;

import lombok.Data;

import java.util.List;
@Data
public class CategoriesCondition extends AbstractCondition {
    boolean contains = true;
    private List<String> categories;
}
