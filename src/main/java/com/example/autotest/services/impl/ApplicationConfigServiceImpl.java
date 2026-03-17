package com.example.autotest.services.impl;

import com.example.autotest.dto.CaseConfigV2;
import com.example.autotest.dto.CityDto;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.awt.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.support.DefaultSingletonBeanRegistry;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.inspector.TagInspector;
import org.yaml.snakeyaml.nodes.Tag;

import com.example.autotest.AutotestApplication;
import com.example.autotest.dto.ApplicationConfig;
import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.CustomerInfo;
import com.example.autotest.dto.PaymentModeInfo;
import com.example.autotest.dto.Validation;
import com.example.autotest.dto.ValidationsWrapper;
import com.example.autotest.services.ApplicationConfigService;

@Component
@Slf4j
@RequiredArgsConstructor
public class ApplicationConfigServiceImpl implements ApplicationConfigService {

    public static final String CASES = "cases";
    public static final String CASES_V2 = "cases/v2";
    private ApplicationConfig applicationConfig;
    private List<String> standartSteps = List.of("addToCart", "moveToCart", "cart", "checkoutLogin", "checkoutCustomerInfo",
            "checkoutDelivery", "checkoutPayment");

    @PostConstruct
    public void setUp() {
        initConfigs();
    }

    @SneakyThrows
    private void initConfigs() {
        ApplicationConfig config = new ApplicationConfig();
        List<CaseConfig> caseConfigs = new ArrayList<>();
        config.setCases(caseConfigs);
        File directory = new File(CASES);
        log.info("Cases path: {}", directory.getAbsolutePath());
        if (isDirectoryContainsFiles(directory)) {
            List<File> list = Arrays.stream(directory.listFiles()).toList();
            log.info("Files count {}", list.size());
            final LoaderOptions loaderOptions = new LoaderOptions();
            final TagInspector myTagInterceptor = new TagInspector() {
                @Override
                public boolean isGlobalTagAllowed(final Tag tag) {
                    return true;
                }
            };
            loaderOptions.setTagInspector(myTagInterceptor);
            for (File file : list) {
                log.info("Reading file: {}", file.getName());
                if (file.isDirectory()) {
                    continue;
                }
                try (InputStream inputStream = new FileInputStream(file)) {
                    String fileName = file.getName();
                    if (fileName.endsWith("customers.yml")) {
                        Yaml yaml = new Yaml(new Constructor(ApplicationConfig.class, loaderOptions));
                        ApplicationConfig temp = yaml.load(inputStream);
                        config.setCustomers(temp.getCustomers());
                    } else if (fileName.endsWith("payments.yml")) {

                        Yaml yaml = new Yaml(new Constructor(ApplicationConfig.class, loaderOptions));
                        ApplicationConfig temp = yaml.load(inputStream);
                        config.setPaymentModes(temp.getPaymentModes());
                    } else if (fileName.endsWith("cities.yml")) {
                        Yaml yaml = new Yaml(new Constructor(ApplicationConfig.class, loaderOptions));
                        ApplicationConfig temp = yaml.load(inputStream);
                        config.setCities(temp.getCities());
                    } else if (
                            (fileName.toLowerCase().contains("case") || fileName.toLowerCase().contains("_kz_kz_") || fileName.toLowerCase()
                                    .contains("_kz_ru_")) && fileName.endsWith(".yml")) {
                        Yaml yaml = new Yaml(new Constructor(CaseConfig.class, loaderOptions));
                        CaseConfig caseConfig = yaml.load(inputStream);
                        caseConfig.setName(fileName.replace(".yml", ""));
                        caseConfigs.add(caseConfig);
                    }
                }
            }
        }
        initConfigsV2(config);
        applicationConfig = config;
    }

    private void initConfigsV2(ApplicationConfig config) {
        File directory = new File(CASES_V2);
        List<CaseConfig> caseConfigsV2 = new ArrayList<>();
        if (isDirectoryContainsFiles(directory)) {
            List<File> list = Arrays.stream(directory.listFiles()).toList();
            log.info("Files V2 count {}", list.size());
            for (File file : list) {
                try {
                    caseConfigsV2.addAll(convertFileToListOfCases(file));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }
        config.getCases().addAll(caseConfigsV2);
    }

    private static List<CaseConfig> convertFileToListOfCases(File file) throws IOException {
        List<CaseConfig> cases = new ArrayList<>();
        try (InputStream inputStream = new FileInputStream(file)) {
            String fileName = file.getName();
            if (isCaseFileName(fileName)) {
                Yaml yaml = new Yaml(new Constructor(CaseConfigV2.class, new LoaderOptions()));
                CaseConfigV2 caseConfigV2 = yaml.load(inputStream);
                caseConfigV2.setName(fileName.replace(".yml", StringUtils.EMPTY));
                for (String lang : caseConfigV2.getLang()) {
                    for (String customerId : caseConfigV2.getCustomerIds()) {
                        caseConfigV2.getView().stream().map(view -> convertCaseV2ToV1(lang, view, customerId, caseConfigV2))
                                .forEach(cases::add);

                    }
                }
            }
        }
        return cases;
    }

    private static boolean isDirectoryContainsFiles(File directory) {
        return directory.isDirectory() && Objects.nonNull(directory.listFiles());
    }

    private static boolean isCaseFileName(String fileName) {
        return fileName.toLowerCase().contains("case") && fileName.endsWith(".yml");
    }

    private static CaseConfig convertCaseV2ToV1(String lang, String view, String customerId, CaseConfigV2 caseConfigV2) {
        CaseConfig caseConfigV1 = new CaseConfig();
        caseConfigV1.setName(String.join("-", caseConfigV2.getName(), lang, view, customerId));
        if (caseConfigV2.isCitiesValidationRequired()) {
            caseConfigV1.setName(caseConfigV1.getName() + "-cv");
        }
        caseConfigV1.setLang(lang);
        caseConfigV1.setView(view);
        caseConfigV1.setSteps(caseConfigV2.getSteps());
        caseConfigV1.setValidations(caseConfigV2.getValidations());
        caseConfigV1.setClearCookies(caseConfigV2.getClearCookies());
        caseConfigV1.setCustomerId(customerId);
        caseConfigV1.setPaymentMode(caseConfigV2.getPaymentMode());
        caseConfigV1.setMultistore(caseConfigV2.getMultistore());
        caseConfigV1.setProductsToCart(caseConfigV2.getProductsToCart());
        caseConfigV1.setAddedServices(caseConfigV2.getAddedServices());
        caseConfigV1.setValuesToValidate(caseConfigV2.getValuesToValidate());
        caseConfigV1.setDeliveryMode(caseConfigV2.getDeliveryMode());
        caseConfigV1.setCitiesValidationRequired(caseConfigV2.isCitiesValidationRequired());
        caseConfigV1.setCustomerLoggedIn(caseConfigV2.isCustomerLoggedIn());
        return caseConfigV1;
    }

    @Override
    public List<CaseConfig> getCases() {
        return CollectionUtils.emptyIfNull(applicationConfig.getCases()).stream().map(CaseConfig::clone).toList();
    }

    @Override
    public List<CityDto> getCities(boolean withTradeIn) {
        Stream<CityDto> stream = CollectionUtils.emptyIfNull(applicationConfig.getCities()).stream();
        if (withTradeIn) {
            return stream.map(CityDto::clone).filter(CityDto::isTradeInEnabled).toList();
        }
        return stream.map(CityDto::clone).toList();
    }

    @Override
    public CustomerInfo getCustomer(final String id) {
        return MapUtils.emptyIfNull(applicationConfig.getCustomers()).get(id).clone();
    }

    @Override
    public PaymentModeInfo getPaymentMode(final String id) {
        return CollectionUtils.emptyIfNull(applicationConfig.getPaymentModes()).stream().filter(mode -> mode.getName().equals(id))
                .findFirst().map(PaymentModeInfo::clone).orElse(null);
    }

    @Override
    public List<PaymentModeInfo> getPaymentModes() {
        return new ArrayList<>(CollectionUtils.emptyIfNull(applicationConfig.getPaymentModes()));
    }

    @Override
    public CaseConfig getCaseForId(String id) {
        return applicationConfig.getCases().stream().filter(caseConfig -> caseConfig.getName().equals(id)).findFirst()
                .map(CaseConfig::clone).orElseThrow(() -> new IllegalArgumentException("No such case with id " + id));
    }

    @Override
    @SneakyThrows
    public void addValidation(final Validation validation) {
        ValidationsWrapper wrapper;
        String resourcePath = AutotestApplication.class.getClassLoader().getResource(CASES).getPath();
        File validations = Arrays.stream(new File(resourcePath).listFiles()).filter(file -> file.getName().endsWith("validations.yml"))
                .findFirst().get();
        Yaml yaml = new Yaml(new Constructor(ValidationsWrapper.class, new LoaderOptions()));
        try (InputStream inputStream = new FileInputStream(validations)) {
            wrapper = yaml.load(inputStream);
        }
        wrapper.getValidations().add(validation);
        try (FileWriter writer = new FileWriter(validations);) {
            yaml.dump(wrapper, writer);
        }
    }

    @SneakyThrows
    @Override
    public List<Validation> getValidations() {
        String resourcePath = AutotestApplication.class.getClassLoader().getResource(CASES).getPath();
        File validations = Arrays.stream(new File(resourcePath).listFiles()).filter(file -> file.getName().endsWith("validations.yml"))
                .findFirst().get();
        Yaml yaml = new Yaml(new Constructor(ValidationsWrapper.class, new LoaderOptions()));
        ValidationsWrapper wrapper = null;
        try (InputStream inputStream = new FileInputStream(validations)) {
            wrapper = yaml.load(inputStream);
        }
        return wrapper.getValidations();
    }

    @Override
    public void reloadConfig() {
        initConfigs();
    }

    @Override
    public CaseConfig updateCaseConfig(final String caseName, final CaseConfig changedCase) {
        final CaseConfig originalCase = getCaseForId(caseName);
        try {
            new File(CASES + "/" + originalCase.getName() + ".yml").delete();
        } catch (Exception ex) {
            log.error("Could not delete " + CASES + "/" + originalCase.getName() + ".yml", ex);
        }
        fillCaseConfig(changedCase, originalCase);
        saveToYamlFile(originalCase, originalCase.getName());
        return changedCase;
    }

    private void fillCaseConfig(CaseConfig source, CaseConfig target) {
        target.setName(source.getName());
        target.setCustomerLoggedIn(source.isCustomerLoggedIn());
        target.setPaymentMode(source.getPaymentMode());
        target.setCitiesValidationRequired(source.isCitiesValidationRequired());
        target.setDeliveryMode(source.getDeliveryMode());
        target.setProductsToCart(source.getProductsToCart());
        target.setAddedServices(source.getAddedServices());
        target.setLang(source.getLang());
        target.setMultistore(source.getMultistore());
        target.setView(source.getView());
        target.setClearCookies(source.getClearCookies());
        fillEmptyFieldsWithDefaultValues(target);
    }

    @Override
    public CaseConfig createCaseConfig(final CaseConfig caseConfig) {
        try {
            getCaseForId(caseConfig.getName());
        } catch (IllegalArgumentException e) {
            fillEmptyFieldsWithDefaultValues(caseConfig);
            saveToYamlFile(caseConfig, null);
            applicationConfig.getCases().add(caseConfig);
            return caseConfig;
        }
        throw new IllegalArgumentException("Case already exists " + caseConfig.getName());

    }

    private void fillEmptyFieldsWithDefaultValues(final CaseConfig caseConfig) {
        if (!caseConfig.getName().contains("Case")) {
            caseConfig.setName(caseConfig.getName() + "Case");
        }
        if (CollectionUtils.isEmpty(caseConfig.getSteps())) {
            caseConfig.setSteps(standartSteps);
        }
        if (StringUtils.isBlank(caseConfig.getView())) {
            caseConfig.setView("desktop");
        }
        if (StringUtils.isBlank(caseConfig.getPaymentMode())) {
            caseConfig.setPaymentMode("kz-halykePayPaymentMode");
        }
        if (StringUtils.isBlank(caseConfig.getLang())) {
            caseConfig.setPaymentMode("kz_ru");
        }
        if (StringUtils.isBlank(caseConfig.getCustomerId())) {
            caseConfig.setPaymentMode("guest");
        }
    }

    public boolean saveToYamlFile(CaseConfig caseConfig, String fileName) {
        String filePath;
        if (StringUtils.isBlank(fileName)) {
            filePath = CASES + "/" + caseConfig.getName() + ".yml";
        } else {
            filePath = CASES + "/" + fileName + ".yml";
        }
        try (Writer writer = new FileWriter(filePath)) {
            Yaml yaml = new Yaml();
            yaml.dump(caseConfig, writer);
            log.info("Data successfully written to " + filePath);
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }

}
