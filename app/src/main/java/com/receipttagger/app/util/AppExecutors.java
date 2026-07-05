package com.receipttagger.app.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppExecutors {

    private static volatile AppExecutors instance;

    private final ExecutorService diskIo;
    private final Handler mainThread;

    private AppExecutors() {
        diskIo = Executors.newSingleThreadExecutor();
        mainThread = new Handler(Looper.getMainLooper());
    }

    public static AppExecutors getInstance() {
        if (instance == null) {
            synchronized (AppExecutors.class) {
                if (instance == null) {
                    instance = new AppExecutors();
                }
            }
        }
        return instance;
    }

    public void diskIo(Runnable runnable) {
        diskIo.execute(runnable);
    }

    public void mainThread(Runnable runnable) {
        mainThread.post(runnable);
    }
}
