package com.qualys.itam.psapi.dsservice.es;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qualys.itam.psapi.deserializer.AssetDetailsDeserializer;
import lombok.Data;

/**
 * Created by shinge on 8/1/2019.
// */
@Data
@JsonDeserialize(using = AssetDetailsDeserializer.class)
public class AssetDetails {

    private String assetUUID;
    private String name;
    private String lastLoggedOnUser;
    private String type;
    private String osCategory;
}
