package com.qualys.itam.psapi.util;

import org.apache.commons.lang.StringUtils;
import com.qualys.itam.psapi.service.Constants;

/**
 * Utility class
 */
public class APIUtils {

    public static final Long DEFAULT_DATE_LONG = new Long(-1);

    public static Long getDate(Long value) {
        if (value == null || value == 0 || value == -1)
            return DEFAULT_DATE_LONG;
        return value;
    }

    public static boolean isEmpty(String value){
        return value==null|| StringUtils.isEmpty(value)||"null".equalsIgnoreCase(value)?true:false;
    }

    public static String checkAndHandleNA(String value) {

        if (Constants.NA_ARTIFACT_VALUE.equals(value)) {
            value = Constants.EMPTY_ARTIFACT_VALUE;
        }
        return value;
    }
}
