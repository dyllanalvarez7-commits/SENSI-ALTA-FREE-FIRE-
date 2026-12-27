package com.tuapp.sensialta;

interface ITouchService {
    void injectTap(int x, int y);
    void injectSwipe(int x1, int y1, int x2, int y2, int duration);
}
