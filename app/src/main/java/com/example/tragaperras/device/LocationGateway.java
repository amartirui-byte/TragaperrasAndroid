package com.example.tragaperras.device;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Looper;
import android.os.SystemClock;
import com.example.tragaperras.domain.GeoPoint;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Scheduler;

/** Obtiene una única posición por giro; no mantiene seguimiento en segundo plano. */
public final class LocationGateway {
    private final Context context;
    private final Executor executor;
    private final Scheduler io;
    /** Comparte un ejecutor pequeño con las demás tareas del dispositivo. */
    public LocationGateway(Context context, Executor executor, Scheduler io) {
        this.context = context.getApplicationContext(); this.executor = executor; this.io = io;
    }
    /** La ubicación aproximada también es válida; no obliga a conceder precisión GPS. */
    public boolean hasPermission() {
        return context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }
    /** Reutiliza datos de menos de 30 segundos o espera una actualización un máximo de 12 segundos. */
    public Maybe<GeoPoint> current() {
        return Maybe.<GeoPoint>create(emitter -> {
            if (!hasPermission()) { emitter.onComplete(); return; }
            try {
                LocationManager manager = context.getSystemService(LocationManager.class);
                String provider = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                        ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
                if (!manager.isProviderEnabled(provider)) { emitter.onComplete(); return; }
                Location cached = manager.getLastKnownLocation(provider);
                if (cached != null && SystemClock.elapsedRealtimeNanos() - cached.getElapsedRealtimeNanos()
                        <= TimeUnit.SECONDS.toNanos(30)) { emitter.onSuccess(toPoint(cached)); return; }
                if (Build.VERSION.SDK_INT >= 30) {
                    CancellationSignal signal = new CancellationSignal(); emitter.setCancellable(signal::cancel);
                    manager.getCurrentLocation(provider, signal, executor, location -> {
                        if (emitter.isDisposed()) return;
                        if (location == null) emitter.onComplete(); else emitter.onSuccess(toPoint(location));
                    });
                } else {
                    LocationListener listener = new LocationListener() {
                        /** Entrega una sola posición; RxJava cancela la escucha al completar. */
                        @Override public void onLocationChanged(Location location) {
                            if (!emitter.isDisposed()) emitter.onSuccess(toPoint(location));
                        }
                        /** La desactivación del proveedor termina sin inventar una posición. */
                        @Override public void onProviderDisabled(String provider) { if (!emitter.isDisposed()) emitter.onComplete(); }
                        /** No hace falta mantener estado adicional al activar el proveedor. */
                        @Override public void onProviderEnabled(String provider) { }
                        /** Compatibilidad con la interfaz anterior a Android 11. */
                        @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
                    };
                    emitter.setCancellable(() -> manager.removeUpdates(listener));
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper());
                }
            } catch (SecurityException revoked) {
                // Android puede revocar el permiso entre la comprobación y la consulta.
                if (!emitter.isDisposed()) emitter.onComplete();
            }

        }).subscribeOn(io).timeout(12, TimeUnit.SECONDS).onErrorComplete();
    }
    /** Convierte el objeto Android en un dato que el dominio puede almacenar. */
    private GeoPoint toPoint(Location location) {
        return new GeoPoint(location.getLatitude(), location.getLongitude(),
                location.hasAccuracy() ? location.getAccuracy() : 0, location.getTime());
    }
}
