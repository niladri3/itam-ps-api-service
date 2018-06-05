package com.qualys.itam.psapi.model.elasticsearch;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LifeCycle {
    private long gaDate;
    private String stage;
}