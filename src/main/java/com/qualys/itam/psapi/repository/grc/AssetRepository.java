package com.qualys.itam.psapi.repository.grc;

import com.qualys.itam.ps.common.schema.grc.GRCAssetDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.util.CollectionUtils;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class AssetRepository {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public GRCAssetDetails getAssetInfo(String assetUuid) {
        List<GRCAssetDetails> assetDetailsList = null;
        assetDetailsList = jdbcTemplate.query("select a.name, a.uuid, b.ip_address, b.last_checked_in, c.host_name " +
                "from asset a inner join ASSET_SOURCE_INFO i on a.id = i.asset_id inner join ASSET_SOURCE_INFO_QAGENT b " +
                "on i.id = b.id inner join ASSET_HOST c on a.id=c.asset_id where a.uuid = ? and a.deleted=0", new Object[]{assetUuid}, new RowMapper() {
            @Override
            public GRCAssetDetails mapRow(ResultSet resultSet, int i) throws SQLException {
                return GRCAssetDetails.builder().uuid(resultSet.getString("uuid"))
                        .ipAddress(resultSet.getString("ip_address"))
                        .lastCheckedIn(resultSet.getDate("last_checked_in"))
                        .hostname(resultSet.getString("host_name"))
                        .name(resultSet.getString("name"))
                        .build();
            }

        });
        if (CollectionUtils.isEmpty(assetDetailsList)) {
            return null;
        }
        return assetDetailsList.get(0);
    }
}
