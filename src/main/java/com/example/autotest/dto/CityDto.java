package com.example.autotest.dto;

import lombok.Data;
import org.apache.commons.collections4.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class CityDto implements Cloneable {
    private Map<String, String> name;
    private String code;
    private boolean tradeInEnabled;

    @Override
    public CityDto clone() {
        try {
            return (CityDto) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}
