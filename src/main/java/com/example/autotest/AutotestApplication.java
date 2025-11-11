package com.example.autotest;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import com.example.autotest.services.ApplicationConfigService;
import com.example.autotest.services.CaseService;

@Slf4j
@SpringBootApplication
@RequiredArgsConstructor
public class AutotestApplication {
// public class AutotestApplication implements CommandLineRunner {

    // private final CaseService caseService;
    // private final ApplicationConfigService applicationConfigService;
    
    public static void main(String[] args) {
        SpringApplication.run(AutotestApplication.class, args);
    }

    // @Override
    // public void run(String... args) {
    //     log.info("Starting Autotest Application");
    //     caseService.executeCases(applicationConfigService.getCases());
    // }
}
