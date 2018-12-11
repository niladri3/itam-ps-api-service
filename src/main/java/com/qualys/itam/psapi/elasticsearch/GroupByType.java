package com.qualys.itam.psapi.elasticsearch;

import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

/**
 * THis enum holds different types of aggregations that are allowed by the service.
 * Created by dkumar on 12/07/2018.
 */
public enum GroupByType {
    COUNT("count"),
    DISTINCT("distinct");

    @Getter
    private String type;

    GroupByType(String type) {
        this.type = type;
    }

    // List of allowed attribute values.
    private static final Set<String> types = new HashSet<>();

    static {
        getListOfGroupByTypes();
    }

    /**
     * Returns instance of this enum for input group by attribute string.
     *
     * @param attributeValue
     * @return
     */
    public static GroupByType forType(String attributeValue) {
        GroupByType[] statusArr = GroupByType.values();
        for (GroupByType status : statusArr) {
            if (status.type.equalsIgnoreCase(attributeValue)) {
                return status;
            }
        }
        return null;
    }

    private static Set<String> getListOfGroupByTypes() {
        GroupByType[] statusArr = GroupByType.values();
        for (GroupByType status : statusArr) {
            types.add(status.type);
        }

        return types;
    }
}
