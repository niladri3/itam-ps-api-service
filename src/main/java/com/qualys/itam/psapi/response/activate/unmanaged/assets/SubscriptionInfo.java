package com.qualys.itam.psapi.response.activate.unmanaged.assets;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class SubscriptionInfo {
    String module;
    Integer totalIpsPurchased;
    Integer ipsInSubscription;
}
