package com.geopetrolitixai.fs0.geo;

import com.geopetrolitixai.fs0.domain.Asset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CA-FS-G08 — coordenadas relativas + CRS + azimut grid/true + datum vertical.
 */
class CoordinateSystemServiceTest {

    private CoordinateSystemService service;
    private Asset asset;

    @BeforeEach
    void setUp() {
        service = new CoordinateSystemService();
        asset = new Asset();
        asset.setOriginLat(10.5);
        asset.setOriginLon(-75.3);
        asset.setOriginElevation(BigDecimal.ZERO);
        asset.setCrs("EPSG:9377");
        asset.setConvergence(new BigDecimal("1.5"));
        asset.setDeclination(new BigDecimal("-0.5"));
        asset.setDefaultAzimuthReference("grid");
        asset.setVerticalDatumDefault("KB");
        asset.setWaterDepth(new BigDecimal("120.5"));
    }

    // ---------- Relativo → absoluto ----------

    @Test
    @DisplayName("Origen relativo (0,0,0) coincide con origin_point")
    void relativeOriginIsAbsoluteOrigin() {
        AbsolutePosition p = service.toAbsolute(asset,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        assertEquals(10.5, p.latitude(), 1e-9);
        assertEquals(-75.3, p.longitude(), 1e-9);
        assertEquals(0.0, p.elevationMs(), 1e-9);
    }

    @Test
    @DisplayName("+100 m al Norte → +100/111320° de latitud")
    void relativeNorth100mIncreasesLatitude() {
        AbsolutePosition p = service.toAbsolute(asset,
                BigDecimal.ZERO, new BigDecimal("100"), BigDecimal.ZERO);
        assertEquals(10.5 + 100.0 / 111_320.0, p.latitude(), 1e-7);
        assertEquals(-75.3, p.longitude(), 1e-9);
    }

    @Test
    @DisplayName("+100 m al Este → +100/(111320·cos lat)° de longitud")
    void relativeEast100mIncreasesLongitude() {
        AbsolutePosition p = service.toAbsolute(asset,
                new BigDecimal("100"), BigDecimal.ZERO, BigDecimal.ZERO);
        double metersPerDegLon = 111_320.0 * Math.cos(Math.toRadians(10.5));
        assertEquals(10.5, p.latitude(), 1e-9);
        assertEquals(-75.3 + 100.0 / metersPerDegLon, p.longitude(), 1e-7);
    }

    @Test
    @DisplayName("+50 m de profundidad (z positivo) → -50 m de elevación")
    void relativeDepthDecreasesElevation() {
        AbsolutePosition p = service.toAbsolute(asset,
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("50"));
        assertEquals(-50.0, p.elevationMs(), 1e-9);
    }

    @Test
    @DisplayName("Campos nulos se tratan como origen (0,0,0)")
    void nullFieldsDefaultToOrigin() {
        AbsolutePosition p = service.toAbsolute(asset, null, null, null);
        assertEquals(10.5, p.latitude(), 1e-9);
        assertEquals(-75.3, p.longitude(), 1e-9);
        assertEquals(0.0, p.elevationMs(), 1e-9);
    }

    @Test
    @DisplayName("Activo sin origin_point → IllegalArgumentException")
    void assetWithoutOrigin_throws() {
        Asset orphan = new Asset();
        orphan.setCrs("EPSG:9377");
        assertThrows(IllegalArgumentException.class,
                () -> service.toAbsolute(orphan,
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Activo sin CRS → IllegalArgumentException")
    void assetWithoutCrs_throws() {
        Asset orphan = new Asset();
        orphan.setCrs(null);          // ← el default es "EPSG:9377"; forzar null
        orphan.setOriginLat(10.5);
        orphan.setOriginLon(-75.3);
        assertThrows(IllegalArgumentException.class,
                () -> service.toAbsolute(orphan,
                        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    // ---------- Azimut: grid / true / magnetic ----------

    @Test
    @DisplayName("Grid 90° + convergence 1.5° → true 91.5°")
    void gridToTrue_appliesConvergence() {
        BigDecimal trueAz = service.toTrueAzimuth(new BigDecimal("90"), "grid", asset);
        assertEquals(0, trueAz.compareTo(new BigDecimal("91.5")),
                "expected 91.5, got " + trueAz);
    }

    @Test
    @DisplayName("Referencia 'true' → sin cambio")
    void trueReference_isReturnedUnchanged() {
        BigDecimal trueAz = new BigDecimal("90");
        BigDecimal out = service.toTrueAzimuth(trueAz, "true", asset);
        assertEquals(0, out.compareTo(trueAz));
    }

    @Test
    @DisplayName("True 91.5° - convergence 1.5° → grid 90°")
    void trueToGrid_subtractsConvergence() {
        BigDecimal grid = service.toGridAzimuth(new BigDecimal("91.5"), asset);
        assertEquals(0, grid.compareTo(new BigDecimal("90")));
    }

    @Test
    @DisplayName("True 90° - declination (-0.5°) → magnetic 90.5°")
    void trueToMagnetic_subtractsDeclination() {
        BigDecimal mag = service.toMagneticAzimuth(new BigDecimal("90"), asset);
        assertEquals(0, mag.compareTo(new BigDecimal("90.5")));
    }

    // ---------- Datum vertical: KB ↔ MSL ↔ seafloor ----------

    @Test
    @DisplayName("TVD 2000 (KB +25 m sobre MSL) → TVDSS 1975")
    void tvdToTVDSS_subtractsKbElevation() {
        assertEquals(1975.0, service.toTVDSS(2000.0, 25.0), 1e-9);
    }

    @Test
    @DisplayName("TVDSS 1975 → TVD 2000 desde KB")
    void tvdssToTVD_addsKbElevation() {
        assertEquals(2000.0, service.toTVD(1975.0, 25.0), 1e-9);
    }

    @Test
    @DisplayName("TVDSS 1975 - water_depth 120.5 → TVD desde lecho 1854.5")
    void tvdssToTVDfromSeafloor_subtractsWaterDepth() {
        assertEquals(1854.5, service.toTVDfromSeafloor(1975.0, 120.5), 1e-9);
    }

    @Test
    @DisplayName("Ida y vuelta TVD → TVDSS → TVD")
    void roundTrip_tvdThenTvdss() {
        double original = 2000.0;
        double tvdss = service.toTVDSS(original, 25.0);
        assertEquals(original, service.toTVD(tvdss, 25.0), 1e-9);
    }
}