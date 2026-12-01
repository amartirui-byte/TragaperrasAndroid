package com.example.tragaperras.settings;

import android.content.Context;
import android.content.SharedPreferences;

/** Preferencias pequeñas del dispositivo; las monedas y las jugadas siguen en SQLite. */
public final class AppSettings {
    private final SharedPreferences preferences;
    /** Utiliza el contexto de aplicación para no retener una Activity. */
    public AppSettings(Context context) { preferences = context.getSharedPreferences("game_settings", Context.MODE_PRIVATE); }
    /** Indica si la persona quiere escuchar música durante el juego. */
    public boolean musicEnabled() { return preferences.getBoolean("music", true); }
    /** Guarda el interruptor de música sin bloquear la interfaz. */
    public void setMusicEnabled(boolean enabled) { preferences.edit().putBoolean("music", enabled).apply(); }
    /** Permite silenciar los efectos independientemente de la melodía. */
    public boolean effectsEnabled() { return preferences.getBoolean("effects", true); }
    /** Guarda el interruptor de efectos. */
    public void setEffectsEnabled(boolean enabled) { preferences.edit().putBoolean("effects", enabled).apply(); }
    /** La ubicación se activa expresamente desde Ajustes. */
    public boolean locationEnabled() { return preferences.getBoolean("location", false); }
    /** Recuerda si se desea asociar una ubicación a cada nuevo giro. */
    public void setLocationEnabled(boolean enabled) { preferences.edit().putBoolean("location", enabled).apply(); }
    /** La preferencia se comprueba además del permiso de notificaciones del sistema. */
    public boolean notificationsEnabled() { return preferences.getBoolean("notifications", true); }
    /** Guarda si se desean avisos de victoria. */
    public void setNotificationsEnabled(boolean enabled) { preferences.edit().putBoolean("notifications", enabled).apply(); }
    /** Evita insistir con la petición automática si ya se respondió. */
    public boolean notificationAsked() { return preferences.getBoolean("notification_asked", false); }
    /** Marca que se ha explicado y solicitado el permiso. */
    public void setNotificationAsked() { preferences.edit().putBoolean("notification_asked", true).apply(); }
    /** Una cadena vacía identifica la melodía incluida en los recursos de la app. */
    public String musicUri() { return preferences.getString("music_uri", ""); }
    /** Nombre legible del documento elegido, sin depender de su ruta física. */
    public String musicName() { return preferences.getString("music_name", ""); }
    /** Guarda la URI autorizada por el selector de documentos. */
    public void setMusic(String uri, String name) { preferences.edit().putString("music_uri", uri).putString("music_name", name).apply(); }
    /** En Android anterior a 13 guarda el idioma elegido; vacío significa usar el del móvil. */
    public String legacyLanguage() { return preferences.getString("language", ""); }
    /** Persiste la elección manual para dispositivos que no tienen LocaleManager. */
    public void setLegacyLanguage(String language) { preferences.edit().putString("language", language).apply(); }
}
