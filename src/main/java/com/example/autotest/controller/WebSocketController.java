package com.example.autotest.controller;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections4.CollectionUtils;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CaseExecutionDto;
import com.example.autotest.dto.CaseResultDto;
import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.services.CaseService;

@Controller
public class WebSocketController {
    @Autowired
    @Qualifier(value = "applicationConfigServiceImpl")
    private ApplicationConfigService applicationContext;
    @Autowired
    private CaseService caseService;
    @Autowired
    private SimpMessagingTemplate template;

    @MessageMapping("/executeCases")
    public String sendCaseResult(List<String> caseList) {
        Map<String, List<CaseConfig>> cases = new HashMap<>();
        for (String caseId : caseList) {
            try {
                CaseConfig caseForId = applicationContext.getCaseForId(caseId);
                template.convertAndSend("/topic/execution", new CaseExecutionDto(caseId, "preparingCase"));
                if (caseForId.getCustomerId().equalsIgnoreCase("registered")) {
                    List<CaseConfig> topic = cases.getOrDefault("registered", new ArrayList<>());
                    topic.add(caseForId);
                    cases.put("registered", topic);
                } else {
                    List<CaseConfig> topic = cases.getOrDefault("others", new ArrayList<>());
                    topic.add(caseForId);
                    cases.put("others", topic);
                }
            } catch (IllegalArgumentException e) {
                CaseResultDto caseResultDto = new CaseResultDto();
                caseResultDto.setName(caseId);
                caseResultDto.setResult("CASE_NOT_FOUND");
                template.convertAndSend("/topic/cases", caseResultDto);
            }
        }
        
        List<CaseConfig> others = cases.get("others");
        if (CollectionUtils.isNotEmpty(others)) {
            // caseService.executeCasesMultiThread(others, 1);
            caseService.executeCases(others, false);
        }
        List<CaseConfig> registered = cases.get("registered");
        if (CollectionUtils.isNotEmpty(registered)) {
            caseService.executeCases(registered, false);
        }
        return "Received cases";
    }
}
