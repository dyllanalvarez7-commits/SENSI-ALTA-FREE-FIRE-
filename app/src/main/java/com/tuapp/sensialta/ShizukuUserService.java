package com.tuapp.sensialta;

import android.os.RemoteException;
import android.view.MotionEvent;
import android.hardware.input.InputManager;

import rikka.shizuku.SystemServiceHelper;

public class ShizukuUserService extends IUserService.Stub {

    private float sensX = 1.5f;
    private float sensY = 1.5f;

    @Override
    public void setSens(float sx, float sy) {
        this.sensX = sx;
        this.sensY = sy;
    }

    @Override
    public void inyectarToque(float x, float y, int action, long downTime, long eventTime, int pointerId) {
        try {
            MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[1];
            props[0] = new MotionEvent.PointerProperties();
            props[0].id = pointerId;
            props[0].toolType = MotionEvent.TOOL_TYPE_FINGER;

            MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[1];
            coords[0] = new MotionEvent.PointerCoords();
            coords[0].x = x;
            coords[0].y = y;
            coords[0].pressure = 1f;
            coords[0].size = 1f;

            MotionEvent ev = MotionEvent.obtain(
                    downTime, eventTime, action, 1, props, coords,
                    0, 0, 1f, 1f, 0, 0, 0, 0);

            InputManager im = (InputManager) SystemServiceHelper.getSystemService("input");
            im.injectInputEvent(ev, InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);
            ev.recycle();
        } catch (Exception ignored) {}
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
