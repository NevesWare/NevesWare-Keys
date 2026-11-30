package com.flowlabs.hub;

import android.app.Application;

import com.flowlabs.hub.core.Hub;
import com.flowlabs.hub.ui.Theme;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Hub.init(this);
        Theme.load();
    }
}
