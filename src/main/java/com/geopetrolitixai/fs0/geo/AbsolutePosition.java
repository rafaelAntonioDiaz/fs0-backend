package com.geopetrolitixai.fs0.geo;

/**
 * Posición absoluta en WGS84: lat/lon decimales + elevación en metros
 * relativa a MSL (Mean Sea Level).
 */
public record AbsolutePosition(
        double latitude,
        double longitude,
        double elevationMs
) {}
