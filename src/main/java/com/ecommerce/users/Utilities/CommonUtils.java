package com.ecommerce.users.Utilities;

import org.springframework.stereotype.Component;

@Component
public class CommonUtils {

    public static Boolean isNullOrEmpty(String str) {
        return str == null || str.trim().isEmpty() || str.equalsIgnoreCase("null");
    }
}
