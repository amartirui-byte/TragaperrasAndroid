package com.example.tragaperras.device;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import com.example.tragaperras.R;
import com.example.tragaperras.domain.SpinDetails;
import com.example.tragaperras.settings.AppLanguages;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.core.Single;

/** Acceso al Content Provider del calendario mediante tareas RxJava fuera de la interfaz. */
public final class CalendarGateway {
    private final Context application;
    private final Scheduler io;
    /** Calendario que permite añadir eventos, identificado por el proveedor del dispositivo. */
    public static final class DeviceCalendar {
        public final long id;
        public final String name;
        /** Conserva solamente los datos necesarios para que la persona elija. */
        public DeviceCalendar(long id, String name) { this.id = id; this.name = name; }
    }
    /** Comparte el ejecutor de tareas del dispositivo. */
    public CalendarGateway(Context context, Scheduler io) { application = context.getApplicationContext(); this.io = io; }
    /** Lee los calendarios visibles en los que se tiene permiso para escribir. */
    public Single<List<DeviceCalendar>> calendars() {
        return Single.fromCallable(() -> {
            List<DeviceCalendar> list = new ArrayList<>();
            try (Cursor cursor = application.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI,
                    new String[]{CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                            CalendarContract.Calendars.ACCOUNT_NAME},
                    CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL + ">=? AND " + CalendarContract.Calendars.VISIBLE + "=1",
                    new String[]{Integer.toString(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR)},
                    CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " ASC")) {
                if (cursor != null) while (cursor.moveToNext()) list.add(new DeviceCalendar(cursor.getLong(0),
                        cursor.getString(1) + " · " + cursor.getString(2)));
            }
            return list;
        }).subscribeOn(io);
    }
    /** Inserta la victoria en su fecha real; una marca propia impide crear el mismo evento dos veces. */
    public Single<Long> save(SpinDetails details, long calendarId) {
        return Single.fromCallable(() -> insertOnce(details, calendarId)).subscribeOn(io);
    }

    /** Serializa la consulta y la inserción, incluso si se recrea la pantalla durante el guardado. */
    private synchronized long insertOnce(SpinDetails details, long calendarId) {
            if (!details.isVictory()) throw new IllegalArgumentException("La jugada no es una victoria");
            String marker = "tragaperras://victory/" + details.spin.id;
            try (Cursor existing = application.getContentResolver().query(CalendarContract.Events.CONTENT_URI,
                    new String[]{CalendarContract.Events._ID},
                    CalendarContract.Events.CUSTOM_APP_PACKAGE + "=? AND " + CalendarContract.Events.CUSTOM_APP_URI
                            + "=? AND " + CalendarContract.Events.DELETED + "=0",
                    new String[]{application.getPackageName(), marker}, null)) {
                if (existing != null && existing.moveToFirst()) return existing.getLong(0);
            }
            Context context = AppLanguages.wrap(application);
            ContentValues values = new ContentValues();
            values.put(CalendarContract.Events.CALENDAR_ID, calendarId);
            values.put(CalendarContract.Events.DTSTART, details.spin.playedAt);
            values.put(CalendarContract.Events.DTEND, details.spin.playedAt + Math.max(60_000, details.durationMs));
            values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
            values.put(CalendarContract.Events.TITLE, context.getString(R.string.calendar_event_title));
            values.put(CalendarContract.Events.DESCRIPTION, context.getString(R.string.calendar_description,
                    details.spin.prize, details.spin.netChange(), details.spin.balanceAfter));
            values.put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_FREE);
            values.put(CalendarContract.Events.ACCESS_LEVEL, CalendarContract.Events.ACCESS_PRIVATE);
            values.put(CalendarContract.Events.CUSTOM_APP_PACKAGE, application.getPackageName());
            values.put(CalendarContract.Events.CUSTOM_APP_URI, marker);
            Uri saved = application.getContentResolver().insert(CalendarContract.Events.CONTENT_URI, values);
            if (saved == null) throw new IllegalStateException("El calendario no devolvió un evento");
            return ContentUris.parseId(saved);
    }
}
