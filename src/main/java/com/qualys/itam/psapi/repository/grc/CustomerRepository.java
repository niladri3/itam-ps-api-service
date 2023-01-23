package com.qualys.itam.psapi.repository.grc;

import com.qualys.itam.ps.common.cache.data.Customer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class CustomerRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public Customer findByUUID(String uuid){

        List<Customer> customers=jdbcTemplate.query("select * from customer where uuid = ? ", new Object[]{uuid}, new RowMapper() {
            @Override
            public Customer mapRow(ResultSet resultSet, int i) throws SQLException {
                Customer customer=Customer.builder().id(resultSet.getLong("id"))
                        .name(resultSet.getString("name"))
                        .status(resultSet.getString("status"))
                        .subscriptionId(resultSet.getLong("QG_SUBSCRIPTION_ID"))
                        .build();
                return customer;
            }

        });
        return customers.get(0);
    }
}
