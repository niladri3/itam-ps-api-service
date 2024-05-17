package com.qualys.itam.psapi.repository;

import com.qualys.itam.psapi.response.tag.TagDetailsResponse;

import java.util.List;

public interface TagRepository {
    public List<TagDetailsResponse> fetchTagIdFromTagName(List<String> tagNameList, Integer customerId);

    public Integer getCustomerId(String customerUUID);
}
