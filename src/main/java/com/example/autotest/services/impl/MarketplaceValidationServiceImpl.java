package com.example.autotest.services.impl;

import com.example.autotest.services.MarketplaceValidationService;
import com.example.autotest.services.WebDriverService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.HashMap;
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

    private static final String KASPI = "Kaspi";
    private static final String KASPI_URL = "https://kaspi.kz/shop/search/?text=samsung&q=%3AavailableInZones%3AMagnum_ZONE1%3Acategory%3ACategories%3AallMerchants%3A133445566&sort=relevance&filteredByCategory=false&sc=";
    private static final String KASPI_XPATH = "//div[@class='search-result__title']";
    public static final String MARKETPLACES_TOPIC = "/topic/marketplaces";

    private final SimpMessagingTemplate template;
    private final WebDriverService webDriverService;

    @Override
    @SneakyThrows
    public Map<String, String> getProductsCountInMarketplaces() {
        Map<String, String> result = new HashMap<>();
        template.convertAndSend(MARKETPLACES_TOPIC, "preparing environment");
        WebDriver webDriver = webDriverService.getWebDriver("desktop", false);
        try {
            template.convertAndSend("/topic/marketplaces", "KASPI checking");
            webDriver.get(KASPI_URL);
            result.put(KASPI, getProductsCount(webDriver, KASPI_XPATH, KASPI));
            template.convertAndSend("/topic/marketplaces", "HALYK checking");
            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<String> halykResponse = restTemplate.getForEntity(HALYK_URL, String.class);
            Matcher matcher = Pattern.compile("\"products_total\":\\d+").matcher(StringUtils.defaultString(halykResponse.getBody()));
            if (matcher.find()) {
                result.put(HALYK, matcher.group().replaceAll("[^0-9]", StringUtils.EMPTY));
            } else {
                result.put(HALYK, "Not found");
            }
        } finally {
            template.convertAndSend("/topic/marketplaces", "removing unnecessary objects");
            webDriver.quit();
            template.convertAndSend("/topic/marketplaces", "");
        }
        return result;
    }

    private static String getProductsCount(WebDriver webDriver, String xPath, String marketplace) {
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
        return Optional.ofNullable(driver).filter(JavascriptExecutor.class::isInstance)
                .map(JavascriptExecutor.class::cast)
                .map(jsDriver -> jsDriver.executeScript("return document.readyState"))
                .map(Object::toString)
                .map("complete"::equalsIgnoreCase)
                .orElse(false);

    }
}
