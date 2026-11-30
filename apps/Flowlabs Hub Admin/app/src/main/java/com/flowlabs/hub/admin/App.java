package com.flowlabs.hub.admin;

import android.app.Application;

import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.ui.Theme;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Hub.init(this);
        Theme.load();
    }
}
