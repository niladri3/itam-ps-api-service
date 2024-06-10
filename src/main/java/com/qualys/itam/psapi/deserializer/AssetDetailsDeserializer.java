package com.qualys.itam.psapi.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.NullNode;
import com.qualys.itam.psapi.dsservice.es.AssetDetails;

import java.io.IOException;

/**
 * Created by shinge on 8/1/2019.
 */
public class AssetDetailsDeserializer extends StdDeserializer<AssetDetails> {

    public AssetDetailsDeserializer(Class<?> vc) {
        super(vc);
    }

    public AssetDetailsDeserializer() {
        this(null);
    }

    @Override
    public AssetDetails deserialize(JsonParser p, DeserializationContext ctxt) throws IOException, JsonProcessingException {

        AssetDetails assetDetails = new AssetDetails();

        JsonNode sourceNode = p.getCodec().readTree(p);

        assetDetails.setAssetUUID(sourceNode.get("assetUUID").asText());
        JsonNode asset = sourceNode.get("asset");

        if (asset != null && !(asset instanceof NullNode)) {
            JsonNode lastLoggedOnUser = asset.get("lastLoggedOnUser");
            if (lastLoggedOnUser != null && !(lastLoggedOnUser instanceof NullNode)) {
                assetDetails.setLastLoggedOnUser(lastLoggedOnUser.asText());
            }
            JsonNode assetName = asset.get("name");
            if (assetName != null && !(assetName instanceof NullNode)) {
                assetDetails.setName(assetName.asText());
            }
        }
        JsonNode isInventoryJson = sourceNode.get("isInventory");

        if (isInventoryJson != null && !(isInventoryJson instanceof NullNode)) {
            boolean isInventory = isInventoryJson.asBoolean(false);
            if (isInventory) {
                assetDetails.setType("Managed");
            } else {
                assetDetails.setType("Unmanaged");
            }
        }

        JsonNode os = sourceNode.get("operatingSystem");
        if (os != null && !(os instanceof NullNode)) {
            JsonNode osCategory = os.get("category");
            if (osCategory != null && !(osCategory instanceof NullNode)) {
                assetDetails.setOsCategory(osCategory.asText());
            }
        }
        return assetDetails;
    }
}
