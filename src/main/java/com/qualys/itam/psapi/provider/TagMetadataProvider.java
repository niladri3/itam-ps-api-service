package com.qualys.itam.psapi.provider;

import com.qualys.itam.psapi.response.TagMetadata;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
@Slf4j
public class TagMetadataProvider {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public List<TagMetadata> fetchTagMetadataFromGRC(Set<String> ids) {
        List<TagMetadata> tagMetadataList = new ArrayList<>();
        try {
            SqlParameterSource parameters = new MapSqlParameterSource("ids", ids);
            String strQry = "select id, name from GRC.ASSET_TAG where id IN (:ids)";
            tagMetadataList = namedParameterJdbcTemplate.query(strQry, parameters,
                    (rs, rowNum) -> new TagMetadata(rs.getString("id"), rs.getString("name")));

        } catch (Exception e) {
            log.error("Exception occurred while fetching data from GRC asset tag table, Error Message: [{}], exception is  ", e.getMessage(), e);
        }

        return tagMetadataList;

    }

}
