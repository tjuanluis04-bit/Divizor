package com.divisores.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(this, "Android");
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (archivo != null) archivo.onReceiveValue(null);
                archivo = cb;
                startActivityForResult(p.createIntent(), 1);
                return true;
            }
        });
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    private ValueCallback<Uri[]> archivo;

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (archivo == null) return;
        archivo.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
        archivo = null;
    }

    @JavascriptInterface
    public void respaldo(String json) {
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME, "divisores_respaldo_" + System.currentTimeMillis() + ".json");
            v.put(MediaStore.Downloads.MIME_TYPE, "application/json");
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            try (OutputStream out = getContentResolver().openOutputStream(uri)) { out.write(json.getBytes("UTF-8")); }
            runOnUiThread(() -> aviso("Respaldo guardado en Descargas"));
        } catch (Exception e) {
            runOnUiThread(() -> aviso("No se pudo guardar el respaldo."));
        }
    }

    @JavascriptInterface
    public void guardar(String dataUrl, boolean compartir) {
        try {
            byte[] png = Base64.decode(dataUrl.substring(dataUrl.indexOf(',') + 1), Base64.DEFAULT);
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, "divisor_" + System.currentTimeMillis() + ".png");
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Divisores");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            try (OutputStream out = getContentResolver().openOutputStream(uri)) { out.write(png); }
            runOnUiThread(() -> {
                if (compartir) {
                    Intent i = new Intent(Intent.ACTION_SEND).setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, "Compartir"));
                } else aviso("Guardado en Imágenes/Divisores");
            });
        } catch (Exception e) {
            runOnUiThread(() -> aviso("No se pudo guardar. Revisa el espacio libre."));
        }
    }

    private void aviso(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
