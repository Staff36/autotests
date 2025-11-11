package com.example.autotest.services;

import java.util.Date;
import java.util.List;

public interface LogService {
    
    List<String> getLogsForCase(String caseName, Date start, Date end);
}
