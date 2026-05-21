package com.example.autotest.dto.promotions;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

import com.example.autotest.dto.promotions.actions.AbstractAction;
import com.example.autotest.dto.promotions.conditions.AbstractCondition;

@Data
public class Promotion {
    private String code;
    private List<AbstractCondition> conditions;
    private List<AbstractAction> actions;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String site;
}
