package com.qualys.itam.psapi.service;

import com.qualys.itam.psapi.repository.TagRepository;
import com.qualys.itam.psapi.response.tag.TagDetailsResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TagService {

    @Autowired
    private TagRepository tagRepository;

    public List<TagDetailsResponse> getTagDetails(List<String> tagNameList, Integer customerId) {
        List<TagDetailsResponse> list = tagRepository.fetchTagIdFromTagName(tagNameList, customerId);
        return list;
    }

    public Integer getCustomerId(String customerUUID) {
        Integer customerId = tagRepository.getCustomerId(customerUUID);
        return customerId;
    }
}
