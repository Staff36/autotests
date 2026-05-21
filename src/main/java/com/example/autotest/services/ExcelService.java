package com.example.autotest.services;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.dto.promotions.Promotion;

public interface ExcelService {
    String createReport(Map<CaseConfig, List<StepResult>> resultmap);
    List<Promotion> getPromotions(InputStream inputStream);
}
