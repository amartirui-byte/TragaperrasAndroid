package com.example.tragaperras.domain;

/** Agrupa las coordenadas, la precisión y la fecha de una ubicación; sus valores no cambian. */
public final class GeoPoint {
    public final double latitude, longitude;
    public final float accuracyMeters;
    public final long measuredAt;

    /** Rechaza coordenadas imposibles antes de guardarlas. */
    public GeoPoint(double latitude, double longitude, float accuracyMeters, long measuredAt) {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180
                || !Float.isFinite(accuracyMeters) || accuracyMeters < 0 || measuredAt < 0) {
            throw new IllegalArgumentException("Ubicación no válida");
        }
        this.latitude = latitude; this.longitude = longitude;
        this.accuracyMeters = accuracyMeters; this.measuredAt = measuredAt;
    }
}
