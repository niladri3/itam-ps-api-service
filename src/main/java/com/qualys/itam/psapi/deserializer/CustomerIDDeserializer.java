package com.qualys.itam.psapi.deserializer;

import com.qualys.itam.psapi.response.tag.CustomerIdResponse;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class CustomerIDDeserializer implements RowMapper<CustomerIdResponse> {
    @Override
    public CustomerIdResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        CustomerIdResponse customerIdResponse = new CustomerIdResponse();
        Integer customer_id = rs.getInt("id");
        customerIdResponse.setCustomerId(customer_id);
        return customerIdResponse;
    }
}
