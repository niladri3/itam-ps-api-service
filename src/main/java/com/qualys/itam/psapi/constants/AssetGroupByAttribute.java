package com.qualys.itam.psapi.constants;

import com.qualys.itam.psapi.exception.ValidationException;
import lombok.Getter;

import java.util.HashSet;
import java.util.Set;

public enum AssetGroupByAttribute {

    ASSET_OPEN_PORT("openPorts.port", "openPorts.port", "openPorts.port", false),
    ASSET_OPEN_PROTOCOL("openPorts.protocol", "openPorts.protocol", "openPorts.protocol", false),
    ASSET_TOTAL_MEMORY("asset.totalMemory", "asset.totalMemory", "asset.totalMemory", false),
    PROCESSOR_SPEED("processors.speed", "processor.speed", "processor.speed", false),
    ASSET_CPUCOUNT("asset.cpuCount", "asset.cpuCount", "asset.cpuCount", false),
    VOLUME_FREE("volumes.free", "volumes.free", "volumes.free", false),
    VOLUME_SIZE("volumes.size", "volumes.size", "volumes.size", false),
    ASSET_TAG("asset.tag", "asset.tag.name", "asset.tag.name", false),
    ASSET_LASTBOOT("asset.lastBoot", "asset.lastBoot", "asset.lastBoot", false),
    ASSET_TIMEZONE("asset.timezone", "asset.timezone", "asset.timezone", false),
    SERVICES_NAME("services.name", "service.name", "service.name", false),
    SERVICES_STATUS("services.status", "service.status", "service.status", false),
    INTERFACE_DNS_ADDRESS("interfaces.dnsAddress", "interface.dnsAddress", "interface.dnsAddress", false),
    HW_CATEGORY1("hardware.category1", "hardware.category1", "hardware.category1", false),
    HW_CATEGORY2("hardware.category2", "hardware.category2", "hardware.category2", false),
    HW_MANUFCATURER("hardware.manufacturer", "hardware.manufacturerId", "hardware.manufacturer", true),
    HW_PRODUCT_ID("hardware.product", "hardware.productId", "hardware.product", true),
    HW_MODEL_ID("hardware.model", "hardware.modelId", "hardware.model", true),
    INVENTORY_SOURCE("inventory.source", "inventory.source", "inventory.source", false),
    INVENTORY_SCANNERID("inventory.scannerID", "inventory.scannerId", "inventory.scannerId", false),
    INVENTORY_SCANNER_LOCATION("inventory.scannerLocation", "inventory.lastLocation", "inventory.lastLocation", false),
    OS_ARCHITECTURE("operatingSystem.architecture", "operatingSystem.architecture", "operatingSystem.architecture", false),
    // TODO : Revisit for the boolean
    OS_CATEGORY("operatingSystem.category", "operatingSystem.categoryId", "operatingSystem.category", true),
    OS_CATEGORY1("operatingSystem.category1", "operatingSystem.category1", "operatingSystem.category1", false),
    OS_CATEGORY2("operatingSystem.category2", "operatingSystem.category2", "operatingSystem.category2", false),
    OS_MKT_VERSION("operatingSystem.marketVersion", "operatingSystem.marketVersionId", "operatingSystem.marketVersion", true),
    OS_EDITION("operatingSystem.edition", "operatingSystem.editionId", "operatingSystem.edition", true),
    OS_VERSION("operatingSystem.version", "operatingSystem.versionId", "operatingSystem.version", true),
    OS_UPDATE("operatingSystem.update", "operatingSystem.updateId", "operatingSystem.update", true),
    OS_PRODUCT_ID("operatingSystem.name", "operatingSystem.productId", "operatingSystem.name", true),
    ACCOUNT_NAME("accounts.username", "users.value", "users.value", false),
    OS_LIFECYCLE_STATE("operatingSystem.lifecycle.stage", "operatingSystem.lifecycle.stage", "operatingSystem.lifecycle.stage", false),
    HW_CONFIDENCE_LEVEL("hardware.typingConfidence", "hardware.confidence.level", "hardware.confidence.level", false),
    OS_CONFIDENCE_LEVEL("operatingSystem.typingConfidence", "operatingSystem.confidence.level", "operatingSystem.confidence.level", false),
    OS_PRODUCT_FAMILY("operatingSystem.productFamily", "operatingSystem.productFamily", "operatingSystem.productFamily", false),
    HW_PRODUCT_FAMILY("hardware.productFamily", "hardware.productFamily", "hardware.productFamily", false);

    // This is attribute value allowed for the clients.
    private String attributeValue;

    /* ES field input attribute value maps to if the group by is intended to be performed on multiple fields.
       e.g. if user wants to group assets by OS market version. It needs us to group assets by (category, publisher, os name and market version).
       Hence, we group by market versionId.
     */
    @Getter
    private String multiFieldGroupByEsAttribute;

    @Getter
    private String countGroupByToken;

    // List of allowed attribute values.
    private static final Set<String> attributeList = new HashSet<>();

    static {
        getListOfAttributeValues();
    }

    private static Set<String> getListOfAttributeValues() {
        AssetGroupByAttribute[] statusArr = AssetGroupByAttribute.values();
        for (AssetGroupByAttribute status : statusArr) {
            attributeList.add(status.getAttributeValue());
        }

        return attributeList;
    }

    /**
     * Boolean used to know if while grouping by the attribute, additional data needs to be read from cache
     * for building the response.
     */
    private boolean cacheReadRequired;


    AssetGroupByAttribute(String attributeValue, String esAttribte, String countGroupByToken, boolean cacheReadRequired) {
        this.attributeValue = attributeValue;
        this.multiFieldGroupByEsAttribute = esAttribte;
        this.countGroupByToken = countGroupByToken;
        this.cacheReadRequired = cacheReadRequired;
    }

    public String getAttributeValue() {
        return attributeValue;
    }

    public void setAttributeValue(String attributeValue) {
        this.attributeValue = attributeValue;
    }

    public boolean isCacheReadRequired() {
        return cacheReadRequired;
    }

    public void setCacheReadRequired(boolean cacheReadRequired) {
        this.cacheReadRequired = cacheReadRequired;
    }

    /**
     * Returns instance of this enum for input group by attribute string.
     *
     * @param attributeValue
     * @return
     */
    public static AssetGroupByAttribute forAttributeValue(String attributeValue) {
        AssetGroupByAttribute[] statusArr = AssetGroupByAttribute.values();
        for (AssetGroupByAttribute status : statusArr) {
            if (status.attributeValue.equalsIgnoreCase(attributeValue)) {
                return status;
            }
        }
        return null;
    }

    /**
     * TODO : More validations.
     *
     * @param value
     * @throws ValidationException
     */
    public static void validate(String value) throws ValidationException {
        AssetGroupByAttribute attribute = forAttributeValue(value);
        if (attribute == null) {
            throw new ValidationException("Invalid group-by attribute [" + value + "]. Allowed values : "
                    + attributeList + ".");
        }
    }
}

