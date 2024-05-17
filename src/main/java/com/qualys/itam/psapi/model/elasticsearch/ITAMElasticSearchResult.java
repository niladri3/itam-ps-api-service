package com.qualys.itam.psapi.model.elasticsearch;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@NoArgsConstructor
public class ITAMElasticSearchResult implements Serializable{

    @JsonProperty
    private String id;

    @JsonProperty
    private Asset asset;

    @JsonProperty
    private OperatingSystem operatingSystem;

    @JsonProperty
    private Hardware hardware;

    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    class Asset {

        @JsonProperty
        private String name;

        @JsonProperty
        private String lastLoggedOnUser;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    class Service {

        @JsonProperty
        private String name;

    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    class Interfaces {

        @JsonProperty
        private String hostname;

        @JsonProperty
        private String addressIpV4;

        @JsonProperty
        private String addressIpV6;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    class OperatingSystem {

        @JsonProperty
        private String fullName;

        @JsonProperty
        private String version;

        @JsonProperty
        private String update;
    }


    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    class Hardware {

        @JsonProperty
        private String fullName;

        @JsonProperty
        private String category2;

    }
}
