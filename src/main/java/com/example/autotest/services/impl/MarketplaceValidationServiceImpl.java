package com.example.autotest.services.impl;

import com.example.autotest.dto.KaspiOfferSkuPriceDto;
import com.example.autotest.dto.KaspiProductSkuPriceRequestDto;
import com.example.autotest.dto.KaspiSkuPriceRequestDto;
import com.example.autotest.dto.KaspiSkuPriceResponseDto;
import com.example.autotest.dto.KaspiSkuPriceRow;
import com.example.autotest.services.MarketplaceValidationService;
import com.example.autotest.services.WebDriverService;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.Header;
import org.apache.http.entity.StringEntity;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.jetbrains.annotations.NotNull;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.example.autotest.util.WebElementUtil.*;

@RequiredArgsConstructor
@Component
@Slf4j
public class MarketplaceValidationServiceImpl implements MarketplaceValidationService {
    private static final String HALYK = "Halyk";
    private static final String HALYK_URL = "https://halykmarket.kz/search-api/search?did=wa5sWKHE0i&seance=X2CAyrqMLt&shop_id=693ff081028570920fd8a6b971eb5e&type=full_search&search_query=samsung&page=1&limit=12&sort_by=popular&order=desc&locations=-1&price_max=&extended=true&merchants=SAMSUNG+ELECTRONICS+KAZAKHSTAN&excluded_merchants=Halyk+Fresh,HalykFresh+Metro,HalykFresh+Dos+Nar,HalykFresh+%D0%A1%D0%B0%D1%83%D1%80%D0%B0%D0%BD,Grand+Bazar,%D0%90%D0%B9%D0%BD%D0%B0+%D0%91%D0%B0%D0%B7%D0%B0%D1%80,%D0%9A%D1%83%D0%B0%D0%BD%D1%8B%D1%88+%D0%91%D0%B0%D0%B7%D0%B0%D1%80,%D0%A6%D0%B5%D0%BD%D1%82%D1%80%D0%B0%D0%BB%D1%8C%D0%BD%D1%8B%D0%B9+%D1%80%D1%8B%D0%BD%D0%BE%D0%BA,%D0%A8%D1%8B%D0%B3%D1%8B%D1%81+%D0%91%D0%B0%D0%B7%D0%B0%D1%80,%D0%91%D0%B0%D0%B7%D0%B0%D1%80+%D0%A1%D0%B0%D1%80%D0%B0%D0%B9%D1%88%D1%8B%D0%BA,HalykFresh+A-Store,HalykFresh+%D0%97%D0%B5%D0%BB%D0%B5%D0%BD%D1%8B%D0%B9+%D0%B1%D0%B0%D0%B7%D0%B0%D1%80&filters_search_by=popularity&brand_limit=5000";
    private static final String KASPI_REST_URL = "https://kaspi.kz/yml/product-view/pl/filters?q=%3AavailableInZones%3AMagnum_ZONE1%3Acategory%3ACategories%3AallMerchants%3A133445566&text=samsung&all=false&sort=relevance&ui=d&i=-1&c=710000000";

    private static final String KASPI = "Kaspi";
    // private static final String KASPI_URL = "https://kaspi.kz/shop/search/?text=samsung&q=%3AavailableInZones%3AMagnum_ZONE1%3Acategory%3ACategories%3AallMerchants%3A133445566&sort=relevance&filteredByCategory=false&sc=";
    // private static final String KASPI_XPATH = "//div[@class='search-result__title']";
    // public static final String MARKETPLACES_TOPIC = "/topic/marketplaces";
    public static final String NOT_FOUND = "Not found";
    public static final String ERROR = "ERROR";

    private final SimpMessagingTemplate template;
    private final WebDriverService webDriverService;

    @Override
    @SneakyThrows
    public Map<String, String> getProductsCountInMarketplaces() {
        Map<String, String> result = new HashMap<>();
        template.convertAndSend("/topic/marketplaces", "KASPI checking");
        RestTemplate restTemplate = new RestTemplate();
        try {
            ResponseEntity<String> halykResponse = restTemplate.getForEntity(HALYK_URL, String.class);
            Matcher matcher = Pattern.compile("\"products_total\":\\d+").matcher(StringUtils.defaultString(halykResponse.getBody()));
            if (matcher.find()) {
                result.put(HALYK, matcher.group().replaceAll("[^0-9]", StringUtils.EMPTY));
            } else {
                result.put(HALYK, NOT_FOUND);
            }
        } catch (Exception e) {
            log.error(e.getMessage());
            result.put(HALYK, ERROR);
        }
        try {
            final ResponseEntity<String> kaspiResponse = restTemplate.exchange(KASPI_REST_URL, HttpMethod.GET,
                    new HttpEntity<>(generateHeadersForKaspi()), String.class);
            String handled = kaspiResponse.getBody().replace("\n", " ");
            Matcher matcher = Pattern.compile("\"Samsung - Официальный магазин\",\\s*\"count\"\\s*:\\s*\\d+").matcher(StringUtils.defaultString(handled));
            if (matcher.find()) {
                result.put(KASPI, matcher.group().replaceAll("[^0-9]", StringUtils.EMPTY));
            } else {
                result.put(KASPI, NOT_FOUND);
            }
        } catch (Exception e) {
            log.error(e.getMessage());
            result.put(KASPI, ERROR);
        }
        return result;
    }

    @Override
    public List<KaspiSkuPriceRow> getKaspiSkuPriceResponseDto(final Map<String, String> products) {
        List<KaspiSkuPriceRow> result = new ArrayList<>();
        RestTemplate restTemplate = new RestTemplate();
        final KaspiSkuPriceRequestDto kaspiSkuPriceRequestDto = generateRequestDto();
        final HttpHeaders headers = generateHeadersForKaspi();
        for (Map.Entry<String, String> product : products.entrySet()) {
            final String sku = product.getKey();
            final String kaspiId = product.getValue();
            String url = "https://kaspi.kz/yml/offer-view/offers/" + kaspiId;
            HttpEntity<KaspiSkuPriceRequestDto> request = new HttpEntity<>(kaspiSkuPriceRequestDto, headers);
            try {
                final ResponseEntity<KaspiSkuPriceResponseDto> response = restTemplate.exchange(url, HttpMethod.POST, request,
                        KaspiSkuPriceResponseDto.class);
                result.add(handlePriceSkuResponse(response.getBody(), sku, kaspiId));
            } catch (Exception e) {
                KaspiSkuPriceRow errorPriceRow = new KaspiSkuPriceRow();
                errorPriceRow.setSku(sku);
                errorPriceRow.setKaspiId(kaspiId);
                errorPriceRow.setComment("Error " + e.getMessage());
            }
        }
        return result;
    }

    @NotNull
    private static HttpHeaders generateHeadersForKaspi() {
        final HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Accept", "application/json; utf=8");
        headers.set("Referer", "https://kaspi.kz/");
        headers.set("Connection", "keep-alive");
        headers.set("User-Agent", "PostmanRuntime/7.51.1");
        headers.set("Accept-Encoding", "gzip, deflate, br");
        return headers;
    }

    @Override
    @SneakyThrows
    public List<KaspiSkuPriceRow> getKaspiSkuPriceResponseDto(final InputStream inputStream) {
        Map<String, String> skuMap = new HashMap<>();
        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            // Get the first sheet from the workbook
            Sheet sheet = workbook.getSheetAt(0);

            // Iterate through each row in the sheet
            Iterator<Row> rowIterator = sheet.iterator();

            while (rowIterator.hasNext()) {
                Row currentRow = rowIterator.next();
                // Skip header row if needed (e.g., if first row)
                if (currentRow.getRowNum() == 0) {
                    continue;
                }
                // Iterate through each cell in the row
                currentRow.getCell(0).setCellType(CellType.STRING);
                final String sku = currentRow.getCell(0).getStringCellValue();
                currentRow.getCell(1).setCellType(CellType.STRING);
                final String kaspiId = currentRow.getCell(1).getStringCellValue();
                skuMap.put(sku, kaspiId);
            }
        }
        return getKaspiSkuPriceResponseDto(skuMap);
    }

    private static KaspiSkuPriceRow handlePriceSkuResponse(KaspiSkuPriceResponseDto response, String sku, String kaspiId) {
        KaspiSkuPriceRow kaspiSkuPriceRow = new KaspiSkuPriceRow();
        kaspiSkuPriceRow.setSku(sku);
        kaspiSkuPriceRow.setKaspiId(kaspiId);
        if (response == null || CollectionUtils.isEmpty(response.getOffers())) {
            kaspiSkuPriceRow.setComment("ERROR");
            return kaspiSkuPriceRow;
        }
        final List<KaspiOfferSkuPriceDto> offers = response.getOffers();
        offers.sort((o1, o2) -> o1.getPrice().compareTo(o2.getPrice()));
        kaspiSkuPriceRow.setBestPrice(offers.get(0).getPrice());
        for (int i = 0; i < offers.size(); i++) {
            final KaspiOfferSkuPriceDto offer = offers.get(i);
            if (offer.getMerchantId().equals("133445566")) {
                kaspiSkuPriceRow.setOurPrice(offer.getPrice());
                kaspiSkuPriceRow.setOurPosition(i + 1);
                break;
            }
        }
        if (kaspiSkuPriceRow.getOurPrice() == null) {
            kaspiSkuPriceRow.setComment("WRONG CARD ID");
        } else {
            kaspiSkuPriceRow.setComment("TOTAL OFFERS: " + offers.size());
        }
        return kaspiSkuPriceRow;
    }

    private static KaspiSkuPriceRequestDto generateRequestDto() {
        KaspiSkuPriceRequestDto request = new KaspiSkuPriceRequestDto();
        request.setPage(0);
        request.setLimit(50);
        request.setCityId("710000000");
        request.setSortOption("PRICE");
        request.setExcellentMerchant(false);
        request.setInstallationId(-1);
        KaspiProductSkuPriceRequestDto productDto = new KaspiProductSkuPriceRequestDto();
        productDto.setBrand("Samsung");
        request.setProduct(productDto);
        return request;
    }

    private static String getProductsCount(final WebDriver webDriver, final String xPath, final String marketplace) {
        if (KASPI.equalsIgnoreCase(marketplace) && isPageLoaded(webDriver)) {
            waitForTime(2000L, marketplace);
            WebElement city = getElementIfAvailable(webDriver, "//a[@data-city-id='710000000']", 3, marketplace);
            if (city != null) {
                moveAndClick(webDriver, city);
            }
        }
        for (int i = 0; i < 7; i++) {
            WebElement marketplaceElement = getElementIfAvailable(webDriver, xPath, 2, marketplace);
            if (marketplaceElement != null) {
                Matcher matcher = Pattern.compile("\\d+").matcher(marketplaceElement.getText());
                if (matcher.find()) {
                    return matcher.group();
                } else {
                    return "Not found";
                }
            }
        }
        return StringUtils.EMPTY;
    }

    private static boolean isPageLoaded(final WebDriver driver) {
        return Optional.ofNullable(driver).filter(JavascriptExecutor.class::isInstance).map(JavascriptExecutor.class::cast)
                .map(jsDriver -> jsDriver.executeScript("return document.readyState")).map(Object::toString)
                .map("complete"::equalsIgnoreCase).orElse(false);

    }
}
