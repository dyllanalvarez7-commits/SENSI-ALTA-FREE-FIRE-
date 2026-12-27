package com.tuapp.sensialta;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private TextView tvEstado;
    private TextView tvResultado;
    private ITouchService touchService;
    private boolean permisoShizuku = false;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> {
                if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    permisoShizuku = true;
                    tvEstado.setText("✅ PERMISO CONCEDIDO");
                    initUserService();
                } else {
                    tvEstado.setText("❌ PERMISO DENEGADO");
                }
            };

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            touchService = ITouchService.Stub.asInterface(service);
            enviarResultado("✅ UserService conectado (inyección lista)");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            touchService = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0D1117"));
        root.setPadding(40, 120, 40, 40);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView titulo = new TextView(this);
        titulo.setText("🔥 SENSI ALTA FREE FIRE");
        titulo.setTextColor(Color.parseColor("#00E5FF"));
        titulo.setTextSize(24);
        titulo.setGravity(Gravity.CENTER);
        root.addView(titulo);

        tvEstado = new TextView(this);
        tvEstado.setText("⏳ Verificando Shizuku...");
        tvEstado.setTextColor(Color.WHITE);
        tvEstado.setTextSize(16);
        tvEstado.setPadding(0, 30, 0, 30);
        root.addView(tvEstado);

        Button btnPermiso = new Button(this);
        btnPermiso.setText("✅ PERMISO CONCEDIDO");
        btnPermiso.setBackgroundColor(Color.parseColor("#1976D2"));
        btnPermiso.setTextColor(Color.WHITE);
        btnPermiso.setOnClickListener(v -> solicitarPermiso());
        root.addView(btnPermiso);

        Button btnEjecutar = new Button(this);
        btnEjecutar.setText("🔥 EJECUTAR COMANDOS");
        btnEjecutar.setBackgroundColor(Color.parseColor("#FF6D00"));
        btnEjecutar.setTextColor(Color.WHITE);
        btnEjecutar.setOnClickListener(v -> ejecutarComandos());
        root.addView(btnEjecutar);

        Button btnOverlay = new Button(this);
        btnOverlay.setText("⚙️ PERMISO VENTANA FLOTANTE");
        btnOverlay.setBackgroundColor(Color.parseColor("#455A64"));
        btnOverlay.setTextColor(Color.WHITE);
        btnOverlay.setOnClickListener(v -> solicitarPermisoOverlay());
        root.addView(btnOverlay);

        Button btnProbarTap = new Button(this);
        btnProbarTap.setText("🎯 PROBAR TOQUE (500,500)");
        btnProbarTap.setBackgroundColor(Color.parseColor("#2E7D32"));
        btnProbarTap.setTextColor(Color.WHITE);
        btnProbarTap.setOnClickListener(v -> probarTap());
        root.addView(btnProbarTap);

        tvResultado = new TextView(this);
        tvResultado.setText("✅ Resultado:\nCódigo de salida: 0");
        tvResultado.setTextColor(Color.parseColor("#B0BEC5"));
        tvResultado.setPadding(0, 30, 0, 0);
        root.addView(tvResultado);

        setContentView(root);

        Shizuku.addRequestPermissionResultListener(permissionListener);

        if (Shizuku.pingBinder()) {
            if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                permisoShizuku = true;
                tvEstado.setText("✅ PERMISO CONCEDIDO");
                initUserService();
            } else {
                tvEstado.setText("⚠️ Pulsa para conceder permiso");
            }
        } else {
            tvEstado.setText("❌ Shizuku no está activo");
        }
    }

    private void solicitarPermiso() {
        if (Shizuku.pingBinder()) {
            Shizuku.requestPermission(100);
        } else {
            tvEstado.setText("❌ Activa Shizuku primero");
        }
    }

    private void solicitarPermisoOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } else {
            enviarResultado("✅ Permiso de ventana flotante ya concedido");
        }
    }

    private void initUserService() {
        try {
            Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
                    new ComponentName(getPackageName(), TouchUserService.class.getName())
            )
                    .daemon(false)
                    .processNameSuffix("touch")
                    .debuggable(false)
                    .version(1);

            Shizuku.bindUserService(args, serviceConnection);
        } catch (Exception e) {
            enviarResultado("❌ Error UserService: " + e.getMessage());
        }
    }

    private void probarTap() {
        new Thread(() -> {
            try {
                if (touchService != null) {
                    touchService.injectTap(500, 500);
                    enviarResultado("✅ Toque inyectado en (500,500)");
                } else {
                    enviarResultado("⚠️ UserService no conectado, usando shell");
                    ejecutarComandos();
                }
            } catch (Exception e) {
                enviarResultado("❌ Error inyectando: " + e.getMessage());
            }
        }).start();
    }

    private void ejecutarComandos() {
        new Thread(() -> {
            String script =
                    "cmd game set --downscale 6.0 com.dts.freefiremax\n" +
                    "cmd game set --downscale 6.0 com.dts.freefireth\n" +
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

            try {
                Process p = Shizuku.newProcess(
                        new String[]{"sh", "-c", script}, null, null);
                int code = p.waitFor();
                String err = "";
                InputStream es = p.getErrorStream();
                if (es != null) {
                    byte[] buf = new byte[1024];
                    int n;
                    StringBuilder sb = new StringBuilder();
                    while ((n = es.read(buf)) > 0) {
                        sb.append(new String(buf, 0, n));
                    }
                    err = sb.toString().trim();
                }
                enviarResultado("Código de salida: " + code + (err.isEmpty() ? "" : "\n" + err));
            } catch (Exception e) {
                enviarResultado("❌ Error: " + e.getMessage());
            }
        }).start();
    }

    private void enviarResultado(String texto) {
        runOnUiThread(() -> tvResultado.setText("✅ Resultado:\n" + texto));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Shizuku.removeRequestPermissionResultListener(permissionListener);
    }
}
