package com.qualys.itam.psapi.util;

import com.qualys.itam.psapi.exception.ValidationException;
import org.apache.commons.lang3.StringUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import java.util.UUID;

public class SanityValidator {
    public static void validateUUIDString(String uuidStr) throws ValidationException {

        String msg = "Input value is not a valid UUID : [" + uuidStr + "].";
        if (StringUtils.isEmpty(uuidStr)) {
            throw new ValidationException(msg);
        }

        UUID uuid = null;
        try {
            uuid = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(msg);
        }
        if (!uuidStr.equals(uuid.toString())) {
            throw new ValidationException(msg);
        }
    }

    public static void pageNumberPageSizeValidation(Integer pageNumber, Integer pageSize) throws Exception {
        if (pageSize >= 10000) {
            throw new Exception("Please reduce the pageSize to less than 10k and try again");
        } else if (pageNumber > 0 && pageNumber * pageSize > 10000) {
            throw new Exception("more than 10K deep navigation is not supported , Please adjust the filter and try again! ");
        }

    }

}
