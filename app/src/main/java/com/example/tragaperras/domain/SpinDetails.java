package com.example.tragaperras.domain;

/** Añade los datos del dispositivo al resultado original sin cambiar las reglas. */
public final class SpinDetails {
    public final SpinResult spin;
    public final GeoPoint location;
    public final long durationMs, calendarEventId;
    public final boolean notificationSent;

    /** Una duración de -1 indica una jugada antigua o una animación interrumpida. */
    public SpinDetails(SpinResult spin, GeoPoint location, long durationMs,
                       long calendarEventId, boolean notificationSent) {
        this.spin = spin; this.location = location; this.durationMs = durationMs;
        this.calendarEventId = calendarEventId; this.notificationSent = notificationSent;
    }

    /** Una victoria aumenta el saldo: una pareja solamente recupera la apuesta. */
    public boolean isVictory() { return spin.netChange() > 0; }
}
