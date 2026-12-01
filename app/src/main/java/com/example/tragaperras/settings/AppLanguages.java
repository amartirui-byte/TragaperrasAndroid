package com.example.tragaperras.settings;

import android.app.LocaleManager;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;

/** Resuelve el idioma del móvil y la elección manual sin mezclar traducciones con la lógica. */
public final class AppLanguages {
    /** Clase de utilidades: no necesita instancias. */
    private AppLanguages() { }

    /** Lee la elección del sistema en Android 13 o la preferencia local en versiones anteriores. */
    public static String selected(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            LocaleList locales = context.getSystemService(LocaleManager.class).getApplicationLocales();
            return locales.isEmpty() ? "" : locales.get(0).getLanguage();
        }
        return new AppSettings(context).legacyLanguage();
    }

    /** Aplica español, inglés o el idioma del dispositivo; Android 13 también refleja la opción en Ajustes. */
    public static void select(Context context, String language) {
        if (!language.isEmpty() && !language.equals("es") && !language.equals("en")) {
            throw new IllegalArgumentException("Idioma no disponible");
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(language));
        } else new AppSettings(context).setLegacyLanguage(language);
    }

    /** Construye un contexto traducido para pantallas, notificaciones y eventos del calendario. */
    public static Context wrap(Context context) {
        String selection = selected(context);
        LocaleList locales;
        if (!selection.isEmpty()) locales = LocaleList.forLanguageTags(selection);
        else if (Build.VERSION.SDK_INT >= 33) locales = context.getSystemService(LocaleManager.class).getSystemLocales();
        else locales = Resources.getSystem().getConfiguration().getLocales();
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocales(locales); config.setLayoutDirection(locales.get(0));
        return context.createConfigurationContext(config);
    }

    /** Obtiene el idioma efectivo para formatear fechas, cantidades y duración. */
    public static Locale locale(Context context) { return context.getResources().getConfiguration().getLocales().get(0); }

    /** La ayuda utiliza los mismos idiomas que las cadenas de la interfaz. */
    public static String helpLanguage(Context context) { return locale(context).getLanguage().equals("en") ? "en" : "es"; }
}
