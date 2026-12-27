package com.tuapp.sensialta;

interface IUserService {
    void setSens(float sx, float sy);
    void inyectarToque(float x, float y, int action, long downTime, long eventTime, int pointerId);
    void destroy();
}
