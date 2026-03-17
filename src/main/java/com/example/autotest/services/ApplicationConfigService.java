package com.example.autotest.services;

import com.example.autotest.dto.CityDto;
import lombok.SneakyThrows;

import java.util.List;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.PaymentModeInfo;
import com.example.autotest.dto.Validation;

public interface ApplicationConfigService {
    
    List<CaseConfig> getCases();
    List<CityDto> getCities(boolean withTradeIn);
    CustomerInfo getCustomer(String id);
    PaymentModeInfo getPaymentMode(String id);
    List<PaymentModeInfo> getPaymentModes();
    CaseConfig getCaseForId(String id);
    void addValidation(Validation validation);
    List<Validation> getValidations();
    void reloadConfig();
    CaseConfig updateCaseConfig(String caseName, CaseConfig caseConfig);
    CaseConfig createCaseConfig(CaseConfig caseConfig);
}
