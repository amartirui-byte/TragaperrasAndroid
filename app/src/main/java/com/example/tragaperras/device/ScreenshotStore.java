package com.example.tragaperras.device;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.core.Single;

/** Captura la tarjeta visible y escribe el PNG fuera del hilo principal. */
public final class ScreenshotStore {
    private final Context context;
    private final Scheduler io;
    /** Recibe un ejecutor compartido; no crea un hilo nuevo por fotografía. */
    public ScreenshotStore(Context context, Scheduler io) { this.context = context.getApplicationContext(); this.io = io; }
    /** Recupera el archivo temporal incluso si Android recrea la Activity durante el selector. */
    public File cachedFile(long spinId) { return new File(context.getCacheDir(), "victory-" + spinId + ".png"); }
    /** Dibuja la vista en su hilo y limita la imagen a 1600 píxeles para controlar el uso de memoria. */
    public Single<File> prepare(View card, long spinId) {
        if (card.getWidth() <= 0 || card.getHeight() <= 0) return Single.error(new IllegalStateException("Vista sin tamaño"));
        float scale = Math.min(1f, 1600f / Math.max(card.getWidth(), card.getHeight()));
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, Math.round(card.getWidth() * scale)),
                Math.max(1, Math.round(card.getHeight() * scale)), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap); canvas.drawColor(0xFFFFFCF5); canvas.scale(scale, scale); card.draw(canvas);
        File file = cachedFile(spinId);
        return Single.fromCallable(() -> {
            try (OutputStream output = new FileOutputStream(file)) {
                // PNG conserva textos y dibujos sin artefactos de compresión.
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) throw new IOException("No se pudo crear la imagen");
                return file;
            } finally { bitmap.recycle(); }
        }).subscribeOn(io).cache();
    }
    /** Publica una imagen propia en la galería sin pedir acceso a las fotografías ajenas. */
    @SuppressWarnings("deprecation")
    public Single<Uri> toGallery(File file, long spinId) {
        return Single.fromCallable(() -> {
            String name = "Tragaperras-" + spinId + "-" + System.currentTimeMillis() + ".png";
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Tragaperras");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);
                Uri uri = context.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IOException("No se pudo crear la imagen en la galería");
                try {
                    copy(file, uri); values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0);
                    context.getContentResolver().update(uri, values, null, null); return uri;
                } catch (Exception error) {
                    context.getContentResolver().delete(uri, null, null); throw error;
                }
            }
            File folder = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Tragaperras");
            if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("No se pudo crear la carpeta");
            File target = new File(folder, name);
            try (FileInputStream input = new FileInputStream(file); OutputStream output = new FileOutputStream(target)) {
                copyBytes(input, output);
            } catch (IOException error) { target.delete(); throw error; }
            MediaScannerConnection.scanFile(context, new String[]{target.getAbsolutePath()}, new String[]{"image/png"}, null);
            return Uri.fromFile(target);
        }).subscribeOn(io).cache();
    }
    /** Escribe en el destino elegido con ACTION_CREATE_DOCUMENT, también sin permisos de almacenamiento. */
    public Single<Uri> toDocument(File file, Uri destination) {
        return Single.fromCallable(() -> { copy(file, destination); return destination; }).subscribeOn(io).cache();
    }
    /** Abre una URI concedida por Android y cierra ambos archivos incluso si falla la copia. */
    private void copy(File file, Uri destination) throws IOException {
        try (FileInputStream input = new FileInputStream(file);
             OutputStream output = context.getContentResolver().openOutputStream(destination, "w")) {
            if (output == null) throw new IOException("No se pudo abrir el destino");
            copyBytes(input, output);
        }
    }
    /** Copia por bloques pequeños para no duplicar la imagen completa en memoria. */
    private void copyBytes(FileInputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192]; int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
    }
}
