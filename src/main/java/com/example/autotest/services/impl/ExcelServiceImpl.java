package com.example.autotest.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFPalette;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.stereotype.Component;

import com.example.autotest.dto.CaseConfig;
import com.example.autotest.dto.StepResult;
import com.example.autotest.dto.promotions.Promotion;
import com.example.autotest.dto.promotions.actions.AbstractAction;
import com.example.autotest.dto.promotions.actions.CartDiscount;
import com.example.autotest.dto.promotions.actions.FixedPriceForProducts;
import com.example.autotest.dto.promotions.actions.ProductDiscount;
import com.example.autotest.dto.promotions.conditions.AbstractCondition;
import com.example.autotest.dto.promotions.conditions.BaseSiteCondition;
import com.example.autotest.dto.promotions.conditions.CartTotalCondition;
import com.example.autotest.dto.promotions.conditions.CategoriesCondition;
import com.example.autotest.dto.promotions.conditions.ConditionType;
import com.example.autotest.dto.promotions.conditions.PaymentModeCondition;
import com.example.autotest.dto.promotions.conditions.ProductsCondition;
import com.example.autotest.dto.promotions.conditions.VoucherCondition;
import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.services.ExcelService;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExcelServiceImpl implements ExcelService {

    private final List<String> reportHeaders = List.of("Name", "UserType", "Lang", "View", "Added services", "PaymentMode", "Delivery mode",
            "Result");
    private final List<String> errorSheetHeaders = List.of("StepName", "Result", "Data");
    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd-HHmmss");
    private final ApplicationConfigService applicationConfigServiceImpl;
    private Map<String, Class<? extends AbstractCondition>> conditions;
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss zzzz yyyy");

    @Override
    public String createReport(final Map<CaseConfig, List<StepResult>> resultmap) {
        String fileName = "CaseReport-" + sdf.format(new Date()) + ".xls";
        try (HSSFWorkbook workBook = new HSSFWorkbook()) {
            prepareCustomColors(workBook);
            HSSFSheet sheet = workBook.createSheet("Report");
            createHeaderRow(sheet, reportHeaders, workBook);
            int rowNum = 1;
            for (Map.Entry<CaseConfig, List<StepResult>> entry : resultmap.entrySet()) {
                CaseConfig caseConfig = entry.getKey();
                List<StepResult> stepResults = entry.getValue();
                HSSFRow caseRow = sheet.createRow(rowNum++);
                createCaseRow(caseRow, caseConfig, stepResults, workBook);
            }
            sizeColumns(sheet, reportHeaders.size());

            Path reportDirectory = Paths.get("src", "main", "resources", "reports", fileName);
            File reportFile = Files.createFile(reportDirectory).toFile();
            workBook.write(reportFile);
        } catch (IOException e) {
            log.error("Error on report creation, [{}]", e.getMessage(), e);
            return null;
        }
        return fileName;
    }

    @Override
    public List<Promotion> getPromotions(final InputStream inputStream) {
        List<Promotion> promotions = new ArrayList<>();
        URL resource = this.getClass().getClassLoader().getResource("data.csv");
        try (CSVReader reader = new CSVReader(new FileReader(resource.getPath()))) {
            List<String[]> records = reader.readAll(); // Reads all, or use readNext() in a loop
            records.remove(0); //remove header
            for (String[] record : records) {
                final Promotion promotion = new Promotion();
                if (!isCurrentDateInRange(record[8], record[9], promotion)) {
                    log.info("Current date is not in the range [{}, {}]", record[0], record[1]);
                    continue;
                } else if (!"Published".equals(record[11])) {
                    log.info("Rule is not published [{}, {}]", record[0], record[1]);
                }
                promotion.setCode(record[0]);
                promotion.setConditions(getAbstractConditions(record[12]));
                promotion.setActions(getAbstractActions(record[13], promotion.getConditions()));
                promotion.setSite(record[2].replace("PromotionGroup", ""));
                promotions.add(promotion);
            }
        } catch (IOException | CsvException e) {
            log.error(e.getMessage(), e);
        }
        return promotions;
    }

    private boolean isCurrentDateInRange(String from, String to, Promotion promotion) {
        LocalDateTime fromDate = LocalDateTime.parse(from, dateTimeFormatter);
        LocalDateTime toDate = LocalDateTime.parse(to, dateTimeFormatter);
        promotion.setStartTime(fromDate);
        promotion.setEndTime(toDate);
        return LocalDateTime.now().isAfter(fromDate) && LocalDateTime.now().isBefore(toDate);
    }

    private List<AbstractAction> getAbstractActions(String action, List<AbstractCondition> conditions) {
        if (StringUtils.isBlank(action)) {
            return List.of();
        }
        final Iterator<AbstractCondition> conditionIterator = new ArrayList<>(conditions).iterator();
        String preparedActions = action.trim().toLowerCase();
        List<AbstractAction> abstractActions = new ArrayList<>();
        final Matcher cartDiscountMatcher = Pattern.compile("apply (\\{kzt=[\\d.]+}|[\\d.]+%) discount on the cart total").matcher(preparedActions);
        while (cartDiscountMatcher.find()) {
            final String cartDiscountAction = cartDiscountMatcher.group().trim();
            final Matcher cartDiscountValueMatcher = Pattern.compile("(\\{kzt=[\\d.]+})|([\\d.]+%)").matcher(cartDiscountAction);
            final CartDiscount cartDiscount = new CartDiscount();
            if (cartDiscountValueMatcher.find()) {
                if (cartDiscountValueMatcher.group().contains("$%")) {
                    cartDiscount.setPercentage(true);
                }
                Matcher cartDiscountDigitsMatcher = Pattern.compile("[\\d.]+").matcher(cartDiscountValueMatcher.group());
                if (cartDiscountDigitsMatcher.find()) {
                    cartDiscount.setValue(Double.parseDouble(cartDiscountDigitsMatcher.group().trim()));
                }
                preparedActions = preparedActions.replaceAll(prepareStringToRemoveFromConditions(cartDiscountAction), "");
                abstractActions.add(cartDiscount);
            }
        }

        final Matcher containerMatcher = Pattern.compile("(apply target price (\\{kzt=[\\d.]+}|[\\d.]+%) on the (qualifying|partner) products)|apply (\\{kzt=[\\d.]+}|[\\d.]+%) discount on the (qualifying|partner) products").matcher(preparedActions);
        
        while (containerMatcher.find()) {
            final String containerDiscountAction = containerMatcher.group().trim();
            final Matcher containerValueMatcher = Pattern.compile("(\\{kzt=[\\d.]+}|[\\d.]+%)").matcher(containerDiscountAction);
            if (containerValueMatcher.find()) {
                Matcher productDiscountDigitsMatcher = Pattern.compile("[\\d.]+").matcher(containerValueMatcher.group());
                AbstractCondition applicableCondition = null;
                while (conditionIterator.hasNext()) {
                    final AbstractCondition condition = conditionIterator.next();
                    if (condition instanceof ProductsCondition || condition instanceof CategoriesCondition) {
                        applicableCondition = condition;
                        break;
                    }
                }
                if (applicableCondition == null) {
                    log.error("No applicable condition found");
                    applicableCondition = new ProductsCondition();
                }
                if (productDiscountDigitsMatcher.find()) {
                    boolean isPercentage = containerMatcher.group().contains("$%");
                    if (containerDiscountAction.contains("target price")) {
                        FixedPriceForProducts fixedPriceForProducts = new FixedPriceForProducts();
                        fixedPriceForProducts.setValue(Double.parseDouble(productDiscountDigitsMatcher.group().trim()));
                        fixedPriceForProducts.setAppliedConditions(List.of(applicableCondition));
                        fixedPriceForProducts.setPercentage(isPercentage);
                        abstractActions.add(fixedPriceForProducts);
                    } else {
                        ProductDiscount productDiscount = new ProductDiscount();
                        productDiscount.setValue(Double.parseDouble(productDiscountDigitsMatcher.group().trim()));
                        productDiscount.setAppliedConditions(List.of(applicableCondition));
                        productDiscount.setPercentage(isPercentage);
                        abstractActions.add(productDiscount);
                    }
                }

                preparedActions = preparedActions.replaceAll(prepareStringToRemoveFromConditions(containerDiscountAction), "");
            }
        }
        
        preparedActions = preparedActions.replaceAll("and", "").replaceAll(",", "").replaceAll("main_", "").replaceAll("[a-z]+ \\(\\s*\\)", "").replace("display message for the rule", "");
        if (!preparedActions.trim().isEmpty()) {
            log.error("Not all Actions parsed: " + preparedActions);
        }
        return abstractActions;
    }

    private List<AbstractCondition> getAbstractConditions(String conditions) {
        if (StringUtils.isBlank(conditions)) {
            return List.of();
        }
        String preparedConditions = conditions.trim().toLowerCase();
        List<AbstractCondition> abstractConditions = new ArrayList<>();
        final Pattern listOfProducts = Pattern.compile("\\[[a-z,\\s\\d-/]+]");
        final Matcher containerMatcher = Pattern.compile("container[-_][a-z]\\s\\([a-z,\\[\\]\\s\\d-/]+\\)").matcher(preparedConditions);
        while (containerMatcher.find()) {
            final String container = containerMatcher.group().trim();
            final Matcher containerNameMatcher = Pattern.compile("container[-_][a-z]").matcher(container);
            final ProductsCondition productsCondition = new ProductsCondition();
            if (containerNameMatcher.find()) {
                final String containerName = containerNameMatcher.group().replaceAll("container[-_]", "").trim();
                productsCondition.setContainerName(containerName);
            }
            final Matcher listOfProductsMatcher = listOfProducts.matcher(container);
            if (listOfProductsMatcher.find()) {
                final String[] products = listOfProductsMatcher.group().replace("[", "").replace("]", "").replace(" ", "").toUpperCase()
                        .split(",");
                productsCondition.setSkusContainer(Arrays.asList(products));
                preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(container), "");
                abstractConditions.add(productsCondition);
            }
        }

        final Matcher voucherMatcher = Pattern.compile("cart has a voucher with codes: \\[[a-z\\d,\\s-/_\u200B]+]")
                .matcher(preparedConditions);
        while (voucherMatcher.find()) {
            final String voucherDescription = voucherMatcher.group().trim();
            final Matcher voucherCode = Pattern.compile("\\[[a-z\\d,\\s-/_\u200B]+]").matcher(voucherDescription);
            if (voucherCode.find()) {
                VoucherCondition voucherCondition = new VoucherCondition();
                final String[] vouchers = voucherCode.group().replace("[", "").replace("]", "").replace(" ", "").toUpperCase().trim()
                        .split(",");
                voucherCondition.setVoucherCode(Arrays.stream(vouchers).toList());
                preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(voucherDescription), "");
                abstractConditions.add(voucherCondition);
            }
        }

        final Matcher couponMatcher = Pattern.compile("coupon code from \\[[a-z\\d,\\s-/_\u200B]+] coupon applied")
                .matcher(preparedConditions);
        while (couponMatcher.find()) {
            final String couponDescription = couponMatcher.group().trim();
            final Matcher couponCode = Pattern.compile("\\[[a-z\\d,\\s-/_\u200B]+]").matcher(couponDescription);
            if (couponCode.find()) {
                VoucherCondition couponCondition = new VoucherCondition();
                final String[] vouchers = couponCode.group().replace("[", "").replace("]", "").replace(" ", "").toUpperCase().trim()
                        .split(",");
                couponCondition.setVoucherCode(Arrays.stream(vouchers).toList());
                couponCondition.setCoupon(true);
                preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(couponDescription), "");
                abstractConditions.add(couponCondition);
            }
        }

        final Matcher containsProducts = Pattern.compile("cart contains any products \\[[a-z,\\s\\d-/]+]").matcher(preparedConditions);
        while (containsProducts.find()) {
            final String container = containsProducts.group().trim();
            final Matcher listOfProductsMatcher = listOfProducts.matcher(container);
            if (listOfProductsMatcher.find()) {
                final String[] products = listOfProductsMatcher.group().replace("[", "").replace("]", "").replace(" ", "").toUpperCase()
                        .split(",");
                final ProductsCondition productsCondition = new ProductsCondition();
                productsCondition.setSkusContainer(Arrays.asList(products));
                preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(container), "");
                abstractConditions.add(productsCondition);
            }
        }

        final Matcher containsCategories = Pattern.compile(
                        "(cart contains any categories \\[[,\\s\\d/]+])|(cart does not contain categories \\[[,\\s\\d/]+])")
                .matcher(preparedConditions);
        while (containsCategories.find()) {
            final String categories = containsCategories.group().trim();
            final Matcher listOfCategoriesMatcher = Pattern.compile("\\[[,\\s\\d-/]+]").matcher(categories);
            if (listOfCategoriesMatcher.find()) {
                final String[] listOfCategories = listOfCategoriesMatcher.group().replace("[", "").replace("]", "").replace(" ", "")
                        .toUpperCase().split(",");
                final CategoriesCondition categoriesCondition = new CategoriesCondition();
                categoriesCondition.setCategories(Arrays.asList(listOfCategories));
                categoriesCondition.setContains(!Pattern.compile("cart does not contain categories").matcher(categories).find());
                preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(categories), "");
                abstractConditions.add(categoriesCondition);
            }
        }

        final Matcher cartTotal = Pattern.compile("cart total [<>=]+ \\{kzt=\\d+}").matcher(preparedConditions);
        while (cartTotal.find()) {
            final String cartTotals = cartTotal.group().trim();
            final Matcher value = Pattern.compile("\\d+").matcher(cartTotals);
            CartTotalCondition cartTotalCondition = new CartTotalCondition();
            if (value.find()) {
                cartTotalCondition.setCartTotal(Double.valueOf(value.group().trim()));
            }
            Matcher condition = Pattern.compile("[<>=]+").matcher(cartTotals);
            ConditionType conditionType = null;
            if (condition.find()) {
                switch (condition.group().trim()) {
                    case ">":
                        conditionType = ConditionType.GREATER;
                        break;
                    case "<":
                        conditionType = ConditionType.LESS;
                        break;
                    case "=":
                        conditionType = ConditionType.EQUALS;
                        break;
                    case ">=":
                        conditionType = ConditionType.GREATER_OR_EQUALS;
                        break;
                    case "<=":
                        conditionType = ConditionType.LESS_OR_EQUALS;
                        break;
                }
            }
            cartTotalCondition.setType(conditionType);
            preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(cartTotals), "");
            abstractConditions.add(cartTotalCondition);
        }

        final Matcher siteMatcher = Pattern.compile("cart belongs to base sites \\[[a-z-_\\d]+]").matcher(preparedConditions);
        while (siteMatcher.find()) {
            final String site = siteMatcher.group().trim();
            Matcher selectedSite = Pattern.compile("\\[[a-z-_]+]").matcher(site);
            BaseSiteCondition baseSiteCondition = new BaseSiteCondition();
            if (selectedSite.find()) {
                baseSiteCondition.setBaseSite(selectedSite.group().replace("[", "").replace("]", "").trim());
            }
            preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(site), "");
            abstractConditions.add(baseSiteCondition);
        }
        
        final Matcher containsPayment = Pattern.compile("cart contain payment modes from \\[[a-z-_\\d]+]").matcher(preparedConditions);
        while (containsPayment.find()) {
            final String payment = containsPayment.group().trim();
            final Matcher paymentMatcher = Pattern.compile("\\[[a-z-_\\d]+]").matcher(payment);
            if (paymentMatcher.find()) {
                final String paymentModeCode = paymentMatcher.group().replace("[", "").replace("]", "").trim();
                final PaymentModeCondition paymentModeCondition = new PaymentModeCondition();
                paymentModeCondition.setPaymentMode(paymentModeCode);
                preparedConditions = preparedConditions.replaceAll(prepareStringToRemoveFromConditions(payment), "");
                abstractConditions.add(paymentModeCondition);
            }
        }
        
        preparedConditions = preparedConditions.replaceAll("and", "").replaceAll("main_", "").replaceAll("[a-z]+ \\(\\s*\\)", "");
        if (!preparedConditions.trim().isEmpty()) {
            log.error("Not all Conditions parsed: " + preparedConditions);
        }
        return abstractConditions;
    }

    private String prepareStringToRemoveFromConditions(String string) {
        return string.replace("[", "\\[").replace("{", "\\{").replace("(", "\\(").replace(")", "\\)");
    }

    private void sizeColumns(HSSFSheet sheet, int columns) {
        for (int i = 0; i < columns; i++) {
            sheet.autoSizeColumn(i, false);
        }
    }

    private void prepareCustomColors(final HSSFWorkbook workBook) {
        HSSFPalette palette = workBook.getCustomPalette();
        //replacing the standard red with freebsd.org red
        palette.setColorAtIndex(IndexedColors.LIGHT_BLUE.index, (byte) 180, //RGB red (0-255)
                (byte) 180, //RGB green
                (byte) 255  //RGB blue
        );
        palette.setColorAtIndex(IndexedColors.LIGHT_GREEN.index, (byte) 180, //RGB red (0-255)
                (byte) 255, //RGB green
                (byte) 180  //RGB blue
        );
        palette.setColorAtIndex(IndexedColors.LIGHT_YELLOW.index, (byte) 255, //RGB red (0-255)
                (byte) 255, //RGB green
                (byte) 180  //RGB blue
        );
    }

    public CellStyle changeCellBackgroundColor(Workbook workbook, IndexedColors color) {
        CellStyle cellStyle = workbook.createCellStyle();
        cellStyle.setBorderTop(BorderStyle.THIN);
        cellStyle.setBorderBottom(BorderStyle.THIN);
        cellStyle.setBorderLeft(BorderStyle.THIN);
        cellStyle.setBorderRight(BorderStyle.THIN);
        if (Objects.nonNull(color)) {
            cellStyle.setFillBackgroundColor(color.getIndex());
            cellStyle.setFillForegroundColor(color.getIndex());
            cellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        return cellStyle;
    }

    private void createHeaderRow(HSSFSheet sheet, List<String> headers, HSSFWorkbook workBook) {
        HSSFRow row = sheet.createRow(0);
        CellStyle headerStyle = changeCellBackgroundColor(workBook, IndexedColors.LIGHT_BLUE);
        for (int i = 0; i < headers.size(); i++) {
            HSSFCell cell = row.createCell(i);
            cell.setCellValue(headers.get(i));
            cell.setCellStyle(headerStyle);
        }
    }

    private void createCaseRow(HSSFRow row, CaseConfig caseConfig, List<StepResult> stepResults, HSSFWorkbook workBook) {

        String resultForListOfStepResults = getResultForListOfStepResults(caseConfig, stepResults, workBook);
        IndexedColors color = "SUCCESS".equalsIgnoreCase(resultForListOfStepResults) ?
                IndexedColors.LIGHT_GREEN :
                IndexedColors.LIGHT_YELLOW;
        CellStyle cellStyle = changeCellBackgroundColor(workBook, color);
        for (int i = 0; i < reportHeaders.size(); i++) {
            HSSFCell cell = row.createCell(i);
            cell.setCellStyle(cellStyle);
            String header = reportHeaders.get(i);
            String value;
            switch (header) {
                case "Name" -> value = caseConfig.getName();
                case "UserType" -> value = applicationConfigServiceImpl.getCustomer(caseConfig.getCustomerId()).getCustomerType();
                case "Lang" -> value = caseConfig.getLang();
                case "View" -> value = StringUtils.defaultIfBlank(caseConfig.getView(), "desktop");
                case "PaymentMode" -> value = caseConfig.getPaymentMode();
                case "Delivery mode" -> value = caseConfig.getDeliveryMode();
                case "Result" -> value = resultForListOfStepResults;
                default -> value = "NO_DATA";
            }
            cell.setCellValue(value);
        }
    }

    private String getResultForListOfStepResults(CaseConfig caseConfig, List<StepResult> stepResults, HSSFWorkbook workBook) {
        if (stepResults.stream().allMatch(StepResult::isSuccess)) {
            return "SUCCESS";
        }
        HSSFSheet errorSheet = workBook.createSheet("ERROR-" + caseConfig.getName());
        createHeaderRow(errorSheet, errorSheetHeaders, workBook);
        for (int i = 0; i < stepResults.size(); i++) {
            HSSFRow row = errorSheet.createRow(i + 1);
            createErrorRow(row, stepResults.get(i), workBook);
        }
        sizeColumns(errorSheet, errorSheetHeaders.size());
        return "FAILURE";
    }

    private void createErrorRow(HSSFRow row, StepResult stepResult, Workbook workBook) {
        CellStyle cellStyle = changeCellBackgroundColor(workBook, null);
        for (int i = 0; i < errorSheetHeaders.size(); i++) {
            HSSFCell cell = row.createCell(i);
            cell.setCellStyle(cellStyle);
            String header = errorSheetHeaders.get(i);
            String value;
            Map<String, String> validationResultMap = stepResult.getValidationResultMap();
            String errorData = validationResultMap.entrySet().stream().map(entry -> entry.getKey() + ": " + entry.getValue())
                    .collect(Collectors.joining(","));
            switch (header) {
                case "StepName" -> value = stepResult.getStepName();
                case "Result" -> value = Boolean.valueOf(stepResult.isSuccess()).toString();
                case "Data" -> value = errorData;
                default -> value = "NO_DATA";
            }
            cell.setCellValue(value);
        }
    }

}
