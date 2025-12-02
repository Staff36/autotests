package com.example.autotest.listeners;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ApplicationReadyEventListener {

    @SneakyThrows
    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser() {
        log.info("Application is ready, starting chrome and moving to autotests page");
        Runtime.getRuntime().exec(new String[]{"cmd", "/c","start chrome http://localhost:9999/main"});
    }

}
