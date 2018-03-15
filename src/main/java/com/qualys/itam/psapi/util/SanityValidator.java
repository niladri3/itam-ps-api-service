package com.qualys.itam.psapi.util;

import com.qualys.itam.psapi.exception.ValidationException;
import org.springframework.util.StringUtils;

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
}
