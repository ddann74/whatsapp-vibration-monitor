package com.whatsapp.vibrationmonitor;

import android.app.Application;

public class MainApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        VibrationController.ensureChannel(this);
    }
}
