package com.qualys.itam.psapi.provider;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserScopedTagsResponse {

    public static final String ALL_ACCESS = "ALL_ACCESS";

    @JsonProperty("error")
    private String error = "na";

    @JsonProperty("allAssetAccessible")
    private Boolean allAssetAccessible = false;

    @JsonProperty("scopedTags")
    private List<UserScopedTag> scopedTags = new ArrayList<>();

    public String getScopedTagIds() {
        if (allAssetAccessible == true)
            return ALL_ACCESS;
        else if (scopedTags != null) {
            return scopedTags.stream()
                    .map(x -> String.valueOf(x.tagId))
                    .collect(Collectors.joining(","));
        } else return "";
    }

    public String getScopedTagUuids() {
        if (allAssetAccessible == true)
            return ALL_ACCESS;
        else if (scopedTags != null) {
            return scopedTags.stream()
                    .map(x -> String.valueOf(x.tagUuid))
                    .collect(Collectors.joining(","));
        } else return "";
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class UserScopedTag {
        @JsonProperty("tagUuid")
        private String tagUuid;
        @JsonProperty("tagId")
        private Long tagId;
    }
}


