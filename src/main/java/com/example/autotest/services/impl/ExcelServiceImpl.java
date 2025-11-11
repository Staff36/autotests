package com.example.autotest.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.services.ExcelService;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExcelServiceImpl implements ExcelService {

    private final List<String> reportHeaders = List.of("Name", "UserType", "Lang", "View", "Added services", "PaymentMode", "Delivery mode",
            "Result");
    private final List<String> errorSheetHeaders = List.of("StepName", "Result", "Data");
    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd-HHmmss");
    private final ApplicationConfigService applicationConfigServiceImpl;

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
    
    private void sizeColumns(HSSFSheet sheet, int columns) {
        for (int i = 0; i < columns; i++) {
            sheet.autoSizeColumn(i, false);
        }
    }
    private void prepareCustomColors(final HSSFWorkbook workBook) {
        HSSFPalette palette = workBook.getCustomPalette();
        //replacing the standard red with freebsd.org red
        palette.setColorAtIndex(IndexedColors.LIGHT_BLUE.index,
                (byte) 180, //RGB red (0-255)
                (byte) 180, //RGB green
                (byte) 255  //RGB blue
        );
        palette.setColorAtIndex(IndexedColors.LIGHT_GREEN.index,
                (byte) 180, //RGB red (0-255)
                (byte) 255, //RGB green
                (byte) 180  //RGB blue
        );
        palette.setColorAtIndex(IndexedColors.LIGHT_YELLOW.index,
                (byte) 255, //RGB red (0-255)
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
