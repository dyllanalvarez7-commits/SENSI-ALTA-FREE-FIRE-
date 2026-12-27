package com.tuapp.sensialta;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;

import org.json.JSONObject;

import java.io.InputStream;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQUEST_CODE = 1001;
    private static final int OVERLAY_REQUEST = 1002;
    private WebView webView;

    private final Shizuku.OnRequestPermissionResultListener listener =
            (requestCode, grantResult) -> {
                if (requestCode == REQUEST_CODE) {
                    boolean granted = (grantResult == PackageManager.PERMISSION_GRANTED);
                    enviarPermiso(granted);
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        webView.addJavascriptInterface(new WebBridge(), "Android");
        setContentView(webView);

        Shizuku.addRequestPermissionResultListener(listener);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(listener);
        super.onDestroy();
    }

    private class WebBridge {
        @JavascriptInterface
        public void verificarEstado() {
            runOnUiThread(() -> {
                if (!Shizuku.pingBinder()) {
                    enviarEstado("❌ Shizuku no está activo. Inícialo primero.");
                    enviarPermiso(false);
                    return;
                }
                if (Shizuku.isPreV11() ||
                        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    enviarPermiso(true);
                } else {
                    enviarPermiso(false);
                }
            });
        }

        @JavascriptInterface
        public void solicitarPermiso() {
            runOnUiThread(() -> {
                if (!Shizuku.pingBinder()) {
                    enviarEstado("❌ Shizuku no está activo.");
                    enviarPermiso(false);
                    return;
                }
                if (Shizuku.isPreV11() ||
                        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    enviarPermiso(true);
                } else {
                    Shizuku.requestPermission(REQUEST_CODE);
                }
            });
        }

        @JavascriptInterface
        public void ejecutarScript() {
            runOnUiThread(() -> {
                if (!tienePermisoShizuku()) return;
                ejecutarComandos();
            });
        }

        @JavascriptInterface
        public void activarZona(float sx, float sy) {
            runOnUiThread(() -> {
                if (!Settings.canDrawOverlays(MainActivity.this)) {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivityForResult(i, OVERLAY_REQUEST);
                    enviarEstado("⚠️ Concede permiso de overlay y vuelve a pulsar ACTIVAR ZONA.");
                    return;
                }
                if (!tienePermisoShizuku()) return;
                Intent svc = new Intent(MainActivity.this, TouchZoneService.class);
                svc.putExtra("sx", sx);
                svc.putExtra("sy", sy);
                startService(svc);
                enviarResultado("Zona activada con X=" + sx + " Y=" + sy);
            });
        }

        @JavascriptInterface
        public void detenerZona() {
            runOnUiThread(() -> {
                stopService(new Intent(MainActivity.this, TouchZoneService.class));
                enviarResultado("Zona detenida.");
            });
        }
    }

    private boolean tienePermisoShizuku() {
        if (!Shizuku.pingBinder()) {
            enviarResultado("Shizuku no está activo ❌");
            return false;
        }
        if (Shizuku.isPreV11() ||
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            return true;
        }
        Shizuku.requestPermission(REQUEST_CODE);
        return false;
    }

    private void ejecutarComandos() {
        new Thread(() -> {
            String script =
                "cmd game set --downscale 0.6 com.dts.freefiremax\n" +
                "cmd game set --downscale 0.6 com.dts.freefireth\n" +
                "settings put system windowsmgr.max_events_per_sec 300\n" +
                "settings put secure touch_blocking_period 0\n" +
                "settings put system high_touch_sensitivity_enable 1\n" +
                "settings put secure edge_exclusion_list 0\n" +
                "settings put system cloud_turbo_sched_enable_speed_touch true\n" +
                "settings put system pointer_speed 7\n" +
                "settings put secure accessibility_touch_slop 1\n" +
                "settings put global tap_duration_threshold 0\n" +
                "settings put global touch_boost 1\n" +
                "settings put global game_touch_response 1\n" +
                "settings put system touch_sampling_rate 120\n" +
                "settings put global touch_movement_prediction_enabled 1\n" +
                "settings put system touch.filter.level 0\n" +
                "settings put system touch.filter.path 0";
            String out = ejecutar(script);
            enviarResultado(out);
        }).start();
    }

    private String ejecutar(String script) {
        try {
            Process p = Shizuku.newProcess(new String[]{"sh", "-c", script}, null, null);
            int code = p.waitFor();
            String err = "";
            InputStream es = p.getErrorStream();
            if (es != null) {
                byte[] buf = new byte[1024];
                int n; StringBuilder sb = new StringBuilder();
                while ((n = es.read(buf)) > 0) sb.append(new String(buf, 0, n));
                err = sb.toString().trim();
            }
            return "Código: " + code + (err.isEmpty() ? "" : "\n" + err);
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private void enviarEstado(String texto) {
        runOnUiThread(() -> {
            if (webView != null) {
                String quoted = JSONObject.quote(texto);
                webView.evaluateJavascript("window.mostrarEstado(" + quoted + ")", null);
            }
        });
    }

    private void enviarPermiso(boolean concedido) {
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript("window.actualizarPermiso(" + concedido + ")", null);
            }
        });
    }

    private void enviarResultado(String texto) {
        runOnUiThread(() -> {
            if (webView != null) {
                String quoted = JSONObject.quote(texto);
                webView.evaluateJavascript("window.mostrarResultado(" + quoted + ")", null);
            }
        });
    }
}
