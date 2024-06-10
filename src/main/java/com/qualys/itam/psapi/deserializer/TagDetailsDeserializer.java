package com.qualys.itam.psapi.deserializer;

import com.qualys.itam.psapi.response.tag.TagDetailsResponse;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class TagDetailsDeserializer implements RowMapper {
    @Override
    public Object mapRow(ResultSet rs, int rowNum) throws SQLException {
        TagDetailsResponse tagDetailsResponse = new TagDetailsResponse();
        tagDetailsResponse.setId(rs.getInt("id"));
        tagDetailsResponse.setName(rs.getString("name"));
        return tagDetailsResponse;
    }
}
