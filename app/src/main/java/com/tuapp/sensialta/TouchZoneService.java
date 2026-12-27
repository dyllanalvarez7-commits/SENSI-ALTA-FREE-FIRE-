package com.tuapp.sensialta;

import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.os.RemoteException;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import rikka.shizuku.Shizuku;

public class TouchZoneService extends Service {

    private WindowManager wm;
    private View overlay;
    private float sensX = 1.5f, sensY = 1.5f;

    private IUserService userService;
    private boolean bound = false;

    private final Shizuku.UserServiceArgs userServiceArgs =
            new Shizuku.UserServiceArgs(new ComponentName("com.tuapp.sensialta", ShizukuUserService.class.getName()))
                    .daemon(false)
                    .processNameSuffix("touch_zone")
                    .debuggable(false)
                    .version(1);

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            userService = IUserService.Stub.asInterface(binder);
            bound = true;
            try { userService.setSens(sensX, sensY); } catch (RemoteException ignored) {}
        }
        @Override
        public void onServiceDisconnected(ComponentName name) {
            bound = false;
            userService = null;
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            sensX = intent.getFloatExtra("sx", 1.5f);
            sensY = intent.getFloatExtra("sy", 1.5f);
        }

        if (!bound) {
            Shizuku.bindUserService(userServiceArgs, serviceConnection);
        }

        if (overlay == null) crearOverlay();
        return START_STICKY;
    }

    private void crearOverlay() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        FrameLayout fl = new FrameLayout(this);
        fl.setBackgroundColor(Color.argb(30, 0, 255, 255)); // semitransparente para ver el área

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;

        fl.setOnTouchListener(new View.OnTouchListener() {
            float lastX, lastY;
            long downTime;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (!bound || userService == null) return true;

                float rawX = e.getRawX();
                float rawY = e.getRawY();

                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        lastX = rawX; lastY = rawY;
                        downTime = e.getDownTime();
                        try {
                            userService.inyectarToque(rawX, rawY,
                                    MotionEvent.ACTION_DOWN, downTime, e.getEventTime(), e.getPointerId(0));
                        } catch (RemoteException ignored) {}
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = (rawX - lastX) * sensX;
                        float dy = (rawY - lastY) * sensY;
                        float newX = lastX + dx;
                        float newY = lastY + dy;
                        try {
                            userService.inyectarToque(newX, newY,
                                    MotionEvent.ACTION_MOVE, downTime, e.getEventTime(), e.getPointerId(0));
                        } catch (RemoteException ignored) {}
                        lastX = rawX; lastY = rawY;
                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        try {
                            userService.inyectarToque(rawX, rawY,
                                    MotionEvent.ACTION_UP, downTime, e.getEventTime(), e.getPointerId(0));
                        } catch (RemoteException ignored) {}
                        return true;
                }
                return true;
            }
        });

        overlay = fl;
        wm.addView(overlay, lp);
    }

    @Override
    public void onDestroy() {
        if (overlay != null && wm != null) {
            wm.removeView(overlay);
            overlay = null;
        }
        if (bound) {
            try {
                if (userService != null) userService.destroy();
            } catch (Exception ignored) {}
            unbindService(serviceConnection);
            bound = false;
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }
}
