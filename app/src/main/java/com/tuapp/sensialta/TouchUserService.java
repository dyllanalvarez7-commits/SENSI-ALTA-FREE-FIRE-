package com.tuapp.sensialta;

import android.content.Context;
import android.hardware.input.InputManager;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;

public class TouchUserService extends ITouchService.Stub {

    private Context context;

    // Constructor vacío obligatorio para Shizuku
    public TouchUserService() {}

    // Constructor con Context (opcional)
    public TouchUserService(Context context) {
        this.context = context;
    }

    @Override
    public void injectTap(int x, int y) {
        injectEvent(x, y, x, y, 50);
    }

    @Override
    public void injectSwipe(int x1, int y1, int x2, int y2, int duration) {
        injectEvent(x1, y1, x2, y2, duration);
    }

    private void injectEvent(int x1, int y1, int x2, int y2, int duration) {
        try {
            InputManager im = (InputManager) context.getSystemService(Context.INPUT_SERVICE);
            long downTime = SystemClock.uptimeMillis();
            long eventTime = downTime;

            MotionEvent down = MotionEvent.obtain(downTime, eventTime,
                    MotionEvent.ACTION_DOWN, x1, y1, 0);
            down.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            im.injectInputEvent(down, InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);
            down.recycle();

            int steps = 10;
            for (int i = 1; i <= steps; i++) {
                eventTime = downTime + (duration * i / steps);
                float x = x1 + (x2 - x1) * i / steps;
                float y = y1 + (y2 - y1) * i / steps;
                MotionEvent move = MotionEvent.obtain(downTime, eventTime,
                        MotionEvent.ACTION_MOVE, x, y, 0);
                move.setSource(InputDevice.SOURCE_TOUCHSCREEN);
                im.injectInputEvent(move, InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);
                move.recycle();
            }

            eventTime = downTime + duration;
            MotionEvent up = MotionEvent.obtain(downTime, eventTime,
                    MotionEvent.ACTION_UP, x2, y2, 0);
            up.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            im.injectInputEvent(up, InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);
            up.recycle();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
