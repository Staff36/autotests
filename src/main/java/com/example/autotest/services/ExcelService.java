package com.example.autotest.services;

import java.util.List;
import java.util.Map;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;

public interface ExcelService {
    String createReport(Map<CaseConfig, List<StepResult>> resultmap);
}
