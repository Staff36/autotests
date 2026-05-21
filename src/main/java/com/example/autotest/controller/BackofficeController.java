package com.example.autotest.controller;

import com.example.autotest.dto.KaspiSkuPriceRow;
import com.example.autotest.dto.MessageDto;
import com.example.autotest.dto.promotions.Promotion;
import com.example.autotest.dto.promotions.actions.FixedPriceForProducts;
import com.example.autotest.services.CaseService;
import com.example.autotest.services.ExcelService;
import com.example.autotest.services.MarketplaceValidationService;

import lombok.SneakyThrows;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.time.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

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
    
    @Autowired
    private ExcelService excelService;
    @Autowired
    private CaseService caseService;

    @GetMapping("/main")
    public String getMainPage() {
        return "index";
    }

    @GetMapping("/kaspi")
    public String getMarketplacePage() {
        return "kaspi";
    }    
    
    @GetMapping("/promotions")
    public String getPromotionsPage() {
        final List<Promotion> promotions = excelService.getPromotions(null);
        for (Promotion promotion : promotions) {
            if (promotion.getActions().stream().anyMatch(FixedPriceForProducts.class::isInstance)&&  "kz".equalsIgnoreCase(promotion.getSite())) {
                caseService.executePromotion(promotion);
            }
        }
        return "promotions";
    }
    
    @GetMapping("/cases")
    @ResponseBody
    public List<CaseConfig> getCases() {
        return applicationConfigService.getCases();
    }

    @PutMapping("/cases/{caseName}")
    @ResponseBody
    public CaseConfig updateCase(@PathVariable String caseName, @RequestBody CaseConfig caseConfig) {
        return applicationConfigService.updateCaseConfig(caseName, caseConfig);
    }

    @PostMapping("/cases")
    @ResponseBody
    public CaseConfig createNewCase(@RequestBody CaseConfig caseConfig) {
        return applicationConfigService.createCaseConfig(caseConfig);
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
    public MessageDto addValidation(@RequestBody Validation validation) {
        applicationConfigService.addValidation(validation);
        MessageDto messageDto = new MessageDto();
        messageDto.setResponse("OK");
        return messageDto;
    }

    @GetMapping("/validation/all")
    @ResponseBody
    public List<Validation> getValidations() {
        return applicationConfigService.getValidations();
    }

    @GetMapping("/reinitialize")
    @ResponseBody
    public MessageDto reinitialize() {
        applicationConfigService.reloadConfig();
        MessageDto messageDto = new MessageDto();
        messageDto.setResponse("OK");
        return messageDto;
    }

    @GetMapping("/marketplaces")
    @ResponseBody
    public Map<String, String> getMarketplaceProductsCount() {
         return marketplaceValidationService.getProductsCountInMarketplaces();
    }

    @PostMapping("/kaspi/manual-price")
    @ResponseBody
    public List<KaspiSkuPriceRow> getPricesForSkus(@RequestBody Map<String, String> skus) {
        return marketplaceValidationService.getKaspiSkuPriceResponseDto(skus);
    }

    @PostMapping("/kaspi/excel-price")
    @ResponseBody
    @SneakyThrows
    public List<KaspiSkuPriceRow> getPricesForExcel(@RequestBody MultipartFile file) {
        return marketplaceValidationService.getKaspiSkuPriceResponseDto(file.getInputStream());
    }
}
