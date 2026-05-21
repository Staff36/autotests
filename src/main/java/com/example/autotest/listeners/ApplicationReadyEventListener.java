package com.example.autotest.listeners;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.awt.Desktop;
import java.net.URI;

@Component
@Slf4j
public class ApplicationReadyEventListener {

    @Value("${app.open-browser-on-startup:true}")
    private boolean openBrowserOnStartup;

    @Value("${server.port:9999}")
    private int serverPort;

    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser() {
        URI mainPageUri = URI.create("http://localhost:" + serverPort + "/main");
        if (!openBrowserOnStartup) {
            log.info("Application is ready. Autotests page: {}", mainPageUri);
            return;
        }
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(mainPageUri);
                log.info("Application is ready, opened autotests page: {}", mainPageUri);
            } else {
                log.info("Application is ready. Open autotests page manually: {}", mainPageUri);
            }
        } catch (Exception e) {
            log.warn("Could not open browser automatically. Open autotests page manually: {}", mainPageUri, e);
        }
    }

}
