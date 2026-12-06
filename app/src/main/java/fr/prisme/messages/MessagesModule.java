package fr.prisme.messages;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import java.util.IdentityHashMap;
import java.util.Map;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class MessagesModule implements IXposedHookLoadPackage {
    static final String TARGET = "com.google.android.apps.messaging";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam load) {
        if (!TARGET.equals(load.packageName) || !TARGET.equals(load.processName)) {
            return;
        }
        XposedHelpers.findAndHookMethod(
                Application.class, "attach", Context.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        Application app = (Application) param.thisObject;
                        if (!param.hasThrowable() && TARGET.equals(app.getPackageName())) {
                            long version = messagesVersion(app);
                            SamsungPalette.install(load.classLoader, app.getResources(), version);
                            RichBubblePalette.install(load.classLoader, version);
                            ComposeGlass.install(app, load.classLoader, version);
                            app.registerActivityLifecycleCallbacks(new Screens(
                                    version == 329729900 || version == 329729910));
                        }
                    }
                });
    }

    static void reportFailure(RuntimeException failure) {
        XposedBridge.log("Prisme Messages: UI update stopped (" +
                failure.getClass().getSimpleName() + ")");
    }

    private static long messagesVersion(Application app) {
        try {
            android.content.pm.PackageInfo info = app.getPackageManager()
                    .getPackageInfo(TARGET, 0);
            return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
        } catch (PackageManager.NameNotFoundException absent) {
            return 0;
        }
    }

    private static final class Screens implements Application.ActivityLifecycleCallbacks {
        private final Map<Activity, ScreenStyle> active = new IdentityHashMap<>();
        private final boolean inspectSamsungBeta;

        Screens(boolean inspectSamsungBeta) {
            this.inspectSamsungBeta = inspectSamsungBeta;
        }

        @Override
        public void onActivityResumed(Activity activity) {
            if (active.containsKey(activity) || activity.getWindow() == null) {
                return;
            }
            try {
                ScreenStyle style = new ScreenStyle(activity.getWindow().getDecorView(),
                        activity.getClass().getName(), inspectSamsungBeta);
                style.start();
                active.put(activity, style);
            } catch (RuntimeException failure) {
                reportFailure(failure);
            }
        }

        @Override
        public void onActivityPaused(Activity activity) {
            ScreenStyle style = active.remove(activity);
            if (style != null) {
                style.stop();
            }
        }

        @Override
        public void onActivityDestroyed(Activity activity) {
            onActivityPaused(activity);
        }

        @Override public void onActivityCreated(Activity activity, Bundle state) {}
        @Override public void onActivityStarted(Activity activity) {}
        @Override public void onActivityStopped(Activity activity) {}
        @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}
    }
}
