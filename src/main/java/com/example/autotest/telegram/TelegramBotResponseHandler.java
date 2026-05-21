package com.example.autotest.telegram;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.telegram.abilitybots.api.sender.MessageSender;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;

// @Component
@Slf4j
@RequiredArgsConstructor
public class TelegramBotResponseHandler {


    @SneakyThrows
    public void replyToButtons(Update update, MessageSender sender) {
        sender.execute(new SendMessage(String.valueOf(update.getMessage().getChatId()), "Im a bot for autotesting"));
    }

    public SendMessage replyToStart(long chatId) {
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId);
        sendMessage.setText("Im a bot for autotesting");
        return sendMessage;
    }

}
