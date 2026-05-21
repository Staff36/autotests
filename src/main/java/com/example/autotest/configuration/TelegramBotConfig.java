package com.example.autotest.configuration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.abilitybots.api.bot.AbilityBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.BotSession;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

// @Configuration
public class TelegramBotConfig {

    // @Autowired
    private AbilityBot abilityBot;

    // @Bean
    public TelegramBotsApi telegramBotsApi() throws TelegramApiException {
        return new TelegramBotsApi(DefaultBotSession.class);
    }

    // @Bean
    public BotSession botSession(TelegramBotsApi botsApi) throws TelegramApiException {
        return botsApi.registerBot(abilityBot);
    }
}
