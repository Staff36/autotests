package com.example.autotest.controller;

import com.example.autotest.services.MarketplaceValidationService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.time.DateUtils;
import org.apache.poi.ss.usermodel.DateUtil;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.Validation;
import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.services.LogService;

@Controller
public class BackofficeController {
    @Autowired
    @Qualifier(value = "applicationConfigServiceImpl")
    private ApplicationConfigService applicationConfigService;
    @Autowired
    private LogService logService;
    @Autowired
    private MarketplaceValidationService marketplaceValidationService;
    
    @GetMapping("/main")
    public String getMainPage() {
        return "index";
    }
    
    @GetMapping("/cases")
    @ResponseBody
    public List<CaseConfig> getCases() {
        return applicationConfigService.getCases();
    }

    @GetMapping("/cases/{caseId}")
    @ResponseBody
    public CaseConfig getCaseFor(@PathVariable String caseId) {
        return applicationConfigService.getCaseForId(caseId);
    }
    
    @SneakyThrows
    @GetMapping("/logs")
    @ResponseBody
    public List<String> getLogsForCase(@RequestParam(name = "case") String caseName, @RequestParam String start, @RequestParam(required = false) String end) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS");
        Date endDate = end == null ? new Date() : DateUtils.addHours(simpleDateFormat.parse(end), 3) ;
        return logService.getLogsForCase(caseName, DateUtils.addHours(simpleDateFormat.parse(start), 3), endDate);    
    }
    
    @PostMapping("/validations")
    @ResponseBody
    public String addValidation(@RequestBody Validation validation) {
        applicationConfigService.addValidation(validation);
        return "OK";
    }

    @GetMapping("/validation/all")
    @ResponseBody
    public List<Validation> getValidations() {
        return applicationConfigService.getValidations();
    }

    @GetMapping("/reinitialize")
    @ResponseBody
    public String   reinitialize() {
        applicationConfigService.reloadConfig();
        return "OK";
    }

    @GetMapping("/marketplaces")
    @ResponseBody
    public Map<String, String> getMarketplaceProductsCount() {
         return marketplaceValidationService.getProductsCountInMarketplaces();
    }
}
