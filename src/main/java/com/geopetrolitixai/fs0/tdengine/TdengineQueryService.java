package com.geopetrolitixai.fs0.tdengine;

import com.geopetrolitixai.fs0.domain.Well;
import com.geopetrolitixai.fs0.dto.FrameDtos.SeriesDto;
import com.geopetrolitixai.fs0.dto.FrameDtos.Point;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class TdengineQueryService {

    private static final Logger log = LoggerFactory.getLogger(TdengineQueryService.class);

    @Value("${fs0.tdengine.url}")
    private String url;

    @Value("${fs0.tdengine.username}")
    private String username;

    @Value("${fs0.tdengine.password}")
    private String password;

    public List<SeriesDto> queryProduction(String assetId, List<Well> wells,
                                           OffsetDateTime from, OffsetDateTime to) throws SQLException {
        List<SeriesDto> out = new ArrayList<>();
        if (wells.isEmpty()) return out;

        String sql = "SELECT ts, oil_bbl, gas_mscf, water_bbl " +
                "FROM well_production_daily " +
                "WHERE asset_id = ? AND well_id = ? " +
                "  AND ts >= ? AND ts < ? " +
                "ORDER BY ts";

        try (Connection conn = DriverManager.getConnection(url, username, password)) {
            for (Well w : wells) {
                List<Point> oil = new ArrayList<>();
                List<Point> gas = new ArrayList<>();
                List<Point> water = new ArrayList<>();

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, assetId);
                    ps.setString(2, w.getId().toString());
                    ps.setTimestamp(3, Timestamp.from(from.toInstant()));
                    ps.setTimestamp(4, Timestamp.from(to.toInstant()));

                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            long ts = rs.getTimestamp("ts").getTime();
                            oil.add(new Point(ts, rs.getDouble("oil_bbl")));
                            gas.add(new Point(ts, rs.getDouble("gas_mscf")));
                            water.add(new Point(ts, rs.getDouble("water_bbl")));
                        }
                    }
                }

                if (!oil.isEmpty()) {
                    out.add(new SeriesDto(w.getId().toString(), w.getName(),
                            "oil_bbl", "bbl", oil));
                    out.add(new SeriesDto(w.getId().toString(), w.getName(),
                            "gas_mscf", "mscf", gas));
                    out.add(new SeriesDto(w.getId().toString(), w.getName(),
                            "water_bbl", "bbl", water));
                }
            }
        }

        log.info("TDengine query: asset={}, wells={}, series={}",
                assetId, wells.size(), out.size());
        return out;
    }
}