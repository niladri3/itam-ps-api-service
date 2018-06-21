package com.qualys.itam.psapi.util;

import com.qualys.itam.psapi.service.Constants;
import org.apache.commons.lang.StringUtils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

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

    // TODO : Validate pattern ?
    public static String formatDateFromLong(String dateInMillis, String pattern) {
        if (!org.springframework.util.StringUtils.isEmpty(dateInMillis)) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(Long.parseLong(dateInMillis));
            Date d = (Date) c.getTime();
            SimpleDateFormat format = new SimpleDateFormat(pattern);
            String time = format.format(d);
            return time;
        }
        return null;
    }
}
