package com.qualys.itam.psapi.response.agms;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.*;

import java.util.List;


@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class NetworkResponse {
    protected Integer totalNoOfRows;
    protected List<Network> items;
    @Data
     public static class Network{
        Long networkId;
        String name;
    }

    public  void main(String[] args) {
        NetworkResponse.Network n;
    }
}
