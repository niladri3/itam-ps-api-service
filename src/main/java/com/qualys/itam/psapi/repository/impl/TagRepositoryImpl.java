package com.qualys.itam.psapi.repository.impl;

import com.qualys.itam.psapi.deserializer.CustomerIDDeserializer;
import com.qualys.itam.psapi.deserializer.TagDetailsDeserializer;
import com.qualys.itam.psapi.repository.TagRepository;
import com.qualys.itam.psapi.response.tag.CustomerIdResponse;
import com.qualys.itam.psapi.response.tag.TagDetailsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
@Slf4j
public class TagRepositoryImpl implements TagRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public static final String inpQry = "select id,name from GRC.asset_tag where name IN ( ";

    public static final String qryStr = "select id from GRC.customer where UUID =  ";

    @Override
    public List<TagDetailsResponse> fetchTagIdFromTagName(List<String> tagNameList, Integer customerId) {
        //jdbcTemplate
        StringBuilder sb = new StringBuilder(inpQry);
        List<TagDetailsResponse> result = new ArrayList<>();
        StringBuilder tagStrBuilder = new StringBuilder();
        for (String tagName : tagNameList) {
            tagStrBuilder.append("'").append(tagName).append("',");
        }
        String tagStr = tagStrBuilder.toString();
        tagStr = tagStr.length() > 0 ? tagStr.substring(0, tagStr.length() - 1) : tagStr;

        if (tagStr != null && customerId != null) {
            sb.append(tagStr + " )  AND customer_id = " + customerId);
        }
        log.info("Querying tag ids for tags:[{}]", tagStr);
        try {
            result = jdbcTemplate.query(sb.toString(), new TagDetailsDeserializer());
        } catch (Exception e) {
            log.error("Exception occurred while executing oracle query or mapping data, , Error Message: [{}], error is : ", e.getMessage(), e);
        }

        return result;

    }

    @Override
    public Integer getCustomerId(String customerUUID) {
        CustomerIdResponse customerId = new CustomerIdResponse();
        String tempStr = "";
        if (customerUUID != null) {
            tempStr = qryStr + "\'" + customerUUID + "\'";
        }
        try {
            customerId = jdbcTemplate.queryForObject(tempStr, new CustomerIDDeserializer());
        } catch (Exception e) {
            log.error("Exception occurred while fetching the customerID, Error Message: [{}], error is  : ", e.getMessage(), e);
        }

        return customerId.getCustomerId();
    }
}