package com.qualys.itam.psapi.model;

import com.datastax.driver.mapping.annotations.Column;
import com.datastax.driver.mapping.annotations.PartitionKey;
import com.datastax.driver.mapping.annotations.Table;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.qualys.itam.ps.common.schema.dto.BaseDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.UUID;

/**
 * A DTO/Table to hold tag metadata
 *
 * @author vsharma
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
@ToString
@Builder
@Table(name = "tag_details")
@EqualsAndHashCode(callSuper = false)
public class TagDto extends BaseDTO {

    @JsonProperty("tagId")
    @PartitionKey(2)
    @Column
    long tagId;

    @JsonProperty("tagUuid")
    @Column
    UUID tagUuid;

    @JsonProperty("customerId")
    @PartitionKey
    @Column
    long customerId;

    @JsonProperty("customerUuid")
    @Column
    UUID customerUuid;

    @JsonProperty("name")
    @Column
    String name;

    @JsonProperty("parentId")
    @Column
    long parentId;

    @JsonIgnore
    @Column
    String icon;

    @JsonProperty("businessImpact")
    @Column
    String businessImpact;


    @JsonProperty("foregroundColor")
    @Column
    long foregroundColor;

    @JsonProperty("backgroundColor")
    @Column
    long backgroundColor;

    @JsonProperty("lastModifiedDate")
    @Column
    long lastModifiedDate;


}
