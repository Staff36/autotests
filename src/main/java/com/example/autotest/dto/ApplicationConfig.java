package com.example.autotest.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ApplicationConfig {
    private Map<String, CustomerInfo> customers;
    private List<PaymentModeInfo> paymentModes;
    private List<CaseConfig> cases;
    private List<CityDto> cities;
}
