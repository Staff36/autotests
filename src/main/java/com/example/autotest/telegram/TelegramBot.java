package com.example.autotest.telegram;

import static org.telegram.abilitybots.api.objects.Locality.USER;
import static org.telegram.abilitybots.api.objects.Privacy.PUBLIC;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.text.MessageFormat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.telegram.abilitybots.api.bot.AbilityBot;
import org.telegram.abilitybots.api.objects.Ability;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;

// @Component
@Slf4j
public class TelegramBot extends AbilityBot {

    // @Autowired
    private TelegramBotResponseHandler responseHandler;


    public TelegramBot(Environment environment) {
        super(environment.getProperty("BOT_TOKEN"), "SECE_autotest_bot");
    }

    public Ability startBot() {
        return Ability
                .builder()
                .name("start")
                .info("Starts the bot")
                .locality(USER)
                .privacy(PUBLIC)
                .enableStats()
                .action(ctx -> responseHandler.replyToStart(299158037))
                .build();
    }

    @Override
    @SneakyThrows
    public void onUpdateReceived(Update update) {
        final String msg = "@" + update.getMessage().getFrom().getUserName() + " в чате [" + update.getMessage().getChatId() + "][" + update.getMessage().getChat().getTitle() + "] написал:"
                + update.getMessage().getText();
        this.sender.execute(new SendMessage("-5176913020", msg));
        log.info("Received message: {}, in chat {}, from []" + update.getMessage().getText(), update.getMessage().getChatId(),  update.getMessage().getFrom().getUserName());
    }
    
    @SneakyThrows
    public void sendAskToEvaluateTKI(String cartId, String model) {
        String message = MessageFormat.format("Оцените пожалуйста в проде [{0}], номер заказа [{1}], любой грейд", model, cartId);
        this.sender.execute(new SendMessage("-980058695", message));
    }

    @Override
    public long creatorId() {
        return 1;
    }
    
}
