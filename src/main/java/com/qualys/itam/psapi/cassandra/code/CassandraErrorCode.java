package com.qualys.itam.psapi.cassandra.code;

import com.qualys.itam.psapi.code.ErrorCode;

public class CassandraErrorCode extends ErrorCode {

    public static final CassandraErrorCode CASSANDRA_READ_EXCEPTION = new CassandraErrorCode("3002", "Unable to read from Cassandra");
    public static final CassandraErrorCode CASSANDRA_NODE_NOT_AVAILABLE_EXCEPTION = new CassandraErrorCode("3003", "Cassandra node not available");
    public static final CassandraErrorCode CASSANDRA_CONFIGURATION_EXCEPTION = new CassandraErrorCode("3004", "Cassandra configuration is not correct");

    protected CassandraErrorCode(String errorCode, String message) {
        super(errorCode, message);
    }
}
