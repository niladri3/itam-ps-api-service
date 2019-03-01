package com.qualys.itam.psapi.model.download;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.psapi.model.elasticsearch.IPInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Set;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DownloadIPInterface extends IPInterface{

    /*@JsonProperty("address")
    //private String address;
    private Set<String> addresses;*/

    private String dnsAddress;

    private String gatewayAddress;


}
