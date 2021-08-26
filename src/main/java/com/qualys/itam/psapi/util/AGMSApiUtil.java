package com.qualys.itam.psapi.util;

import lombok.extern.slf4j.Slf4j;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AGMSApiUtil {
    public String getAGMSErrorText(Exception e){
        String err=e.getMessage().split(": ")[1];

        JSONParser jsonParser=new JSONParser();
        JSONArray jsonArray= null;
        try {
            jsonArray = (JSONArray) jsonParser.parse(err);
        } catch (ParseException parseException) {
            log.error("Error while parsing the AGMS exception message",e);
        }
        return ((JSONObject)jsonArray.get(0)).get("errorMessage").toString();
    }
}
