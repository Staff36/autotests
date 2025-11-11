package com.example.autotest.services.impl;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.net.URL;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.LineIterator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.autotest.AutotestApplication;
import com.example.autotest.services.LogService;

@Slf4j
@Component
public class LogServiceImpl implements LogService {
    
    @Value("${logs.lastfile.path}")
    private String logsPath;
    private final SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private static final String DATE_PATTERN = "^[0-9]{4}-[0-9]{2}-[0-9]{2}\\s[0-9]{2}[:][0-9]{2}[:][0-9]{2}";
    
    
    @SneakyThrows
    @Override
    public List<String> getLogsForCase(final String caseName, final Date start, final Date end) {
        String absolutePath = new File("").getAbsolutePath();
        File file = Path.of(absolutePath, logsPath).toFile();
        List<String> logs = new ArrayList<>();
        if (file.exists()) {
            Pattern pattern = Pattern.compile(DATE_PATTERN);
            

            LineIterator it = FileUtils.lineIterator(file, "UTF-8");
            try {
                while (it.hasNext()) {
                    String line = it.nextLine();
                    Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) {
                        Date parse = simpleDateFormat.parse(matcher.group());
                        if (parse.after(start) && parse.before(end) && line.contains(caseName)) {
                            logs.add(line);
                        }
                    }
                }
            } finally {
                LineIterator.closeQuietly(it);
            }
        }
        return logs;
    }
}
