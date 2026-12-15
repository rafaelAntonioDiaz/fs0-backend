package com.geopetrolitixai.fs0.geo;

import com.geopetrolitixai.fs0.domain.Asset;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Conversiones del §4.4 (FS-0):
 *  - position_rel (x East, y North, z down) → lat/lon/elevation absolutos
 *  - azimut grid ↔ true mediante convergence
 *  - azimut true ↔ magnetic mediante declination
 *  - datum vertical: KB ↔ MSL (TVDSS) ↔ seafloor (offshore)
 *
 * Nota de precisión: la conversión usa aproximación equirectangular
 * (metros-por-grado constantes evaluados en el origen). Error < 1 m
 * para extensiones < ~10 km. Para precisión geodésica (FS-1+),
 * reemplazar por proj4j/JTS.
 */
@Service
public class CoordinateSystemService {

    private static final double METERS_PER_DEGREE_LATITUDE = 111_320.0;

    // ------------------------------------------------------------------
    // Relativo → absoluto
    // ------------------------------------------------------------------

    /**
     * Convierte posición relativa al origen del activo a lat/lon/elevación.
     *
     * Convención:
     *  - x: metros al Este del origen
     *  - y: metros al Norte del origen
     *  - z: metros positivos hacia abajo (profundidad bajo el origen)
     */
    public AbsolutePosition toAbsolute(Asset asset,
                                       BigDecimal relX,
                                       BigDecimal relY,
                                       BigDecimal relZ) {
        if (asset.getCrs() == null || asset.getCrs().isBlank()) {
            throw new IllegalArgumentException("Asset has no crs; cannot interpret coordinates");
        }
        if (asset.getOriginLat() == null || asset.getOriginLon() == null) {
            throw new IllegalArgumentException(
                    "Asset has no origin_point; cannot convert relative → absolute");
        }

        double lat0 = asset.getOriginLat();
        double lon0 = asset.getOriginLon();
        double elev0 = asset.getOriginElevation() != null
                ? asset.getOriginElevation().doubleValue()
                : 0.0;

        double x = relX != null ? relX.doubleValue() : 0.0;
        double y = relY != null ? relY.doubleValue() : 0.0;
        double z = relZ != null ? relZ.doubleValue() : 0.0;

        double metersPerDegLon = METERS_PER_DEGREE_LATITUDE * Math.cos(Math.toRadians(lat0));

        double lat = lat0 + (y / METERS_PER_DEGREE_LATITUDE);
        double lon = lon0 + (x / metersPerDegLon);
        double elevation = elev0 - z;  // z positivo = profundidad bajo el origen

        return new AbsolutePosition(lat, lon, elevation);
    }

    // ------------------------------------------------------------------
    // Azimut: grid ↔ true ↔ magnetic
    // ------------------------------------------------------------------

    /**
     * Convierte azimut referido a grid a azimut verdadero: true = grid + convergence.
     * Si la referencia ya es "true", devuelve el azimut sin cambios.
     */
    public BigDecimal toTrueAzimuth(BigDecimal azimuth, String reference, Asset asset) {
        if (azimuth == null) return null;
        if ("true".equals(reference)) return azimuth;
        double conv = asset.getConvergence() != null
                ? asset.getConvergence().doubleValue()
                : 0.0;
        return azimuth.add(BigDecimal.valueOf(conv));
    }

    /**
     * Convierte azimut verdadero a azimut grid: grid = true - convergence.
     */
    public BigDecimal toGridAzimuth(BigDecimal trueAzimuth, Asset asset) {
        if (trueAzimuth == null) return null;
        double conv = asset.getConvergence() != null
                ? asset.getConvergence().doubleValue()
                : 0.0;
        return trueAzimuth.subtract(BigDecimal.valueOf(conv));
    }

    /**
     * Convierte azimut verdadero a magnético: mag = true - declination.
     * Convención: declination positiva cuando el norte magnético está al Este del norte verdadero.
     */
    public BigDecimal toMagneticAzimuth(BigDecimal trueAzimuth, Asset asset) {
        if (trueAzimuth == null) return null;
        double decl = asset.getDeclination() != null
                ? asset.getDeclination().doubleValue()
                : 0.0;
        return trueAzimuth.subtract(BigDecimal.valueOf(decl));
    }

    // ------------------------------------------------------------------
    // Datum vertical
    // ------------------------------------------------------------------

    /**
     * TVD medido desde KB (Kelly Bushing) → TVDSS (True Vertical Depth Sub-Sea).
     * TVDSS = TVD_KB - KB_elevation.
     * KB_elevation es positivo cuando KB está sobre MSL (caso offshore típico).
     */
    public double toTVDSS(double tvdFromKb, double kbElevation) {
        return tvdFromKb - kbElevation;
    }

    /**
     * TVDSS → TVD desde KB.
     */
    public double toTVD(double tvdss, double kbElevation) {
        return tvdss + kbElevation;
    }

    /**
     * TVDSS → TVD desde el lecho marino (offshore): TVD_fondo = TVDSS - water_depth.
     */
    public double toTVDfromSeafloor(double tvdss, double waterDepth) {
        return tvdss - waterDepth;
    }
}