package com.qualys.itam.psapi.response;

import lombok.Data;

@Data
public class TagMetadata {

    public TagMetadata(String tagId, String tagName) {
        this.tagId = tagId;
        this.tagName = tagName;
    }

    private String tagId;
    private String tagName;

}
