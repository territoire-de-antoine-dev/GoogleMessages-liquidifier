package fr.prisme.messages;

import android.app.Activity;
import android.app.Application;
import android.app.Instrumentation;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class MessagesModule implements IXposedHookLoadPackage {
    static final String TARGET = "com.google.android.apps.messaging";
    private final AtomicBoolean initialized = new AtomicBoolean();

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam load) {
        if (!TARGET.equals(load.packageName) || !TARGET.equals(load.processName)) {
            return;
        }
        XposedBridge.log("Prisme " + BuildConfig.VERSION_NAME + " : scope Google Messages chargé");
        try {
            XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!param.hasThrowable()) {
                        initialize((Application) param.thisObject, "attach");
                    }
                }
            });
        } catch (LinkageError | RuntimeException unavailable) {
            reportBinding("Application.attach", unavailable);
        }
        try {
            XposedHelpers.findAndHookMethod(Instrumentation.class, "callApplicationOnCreate",
                    Application.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            initialize((Application) param.args[0], "onCreate");
                        }
                    });
        } catch (LinkageError | RuntimeException unavailable) {
            reportBinding("Instrumentation.callApplicationOnCreate", unavailable);
        }
    }

    private void initialize(Application app, String entry) {
        if (!TARGET.equals(app.getPackageName()) || !initialized.compareAndSet(false, true)) {
            return;
        }
        long version = messagesVersion(app);
        XposedBridge.log("Prisme " + BuildConfig.VERSION_NAME + " : Messages " + version
                + ", SDK Android " + Build.VERSION.SDK_INT + ", initialisation " + entry);
        // Keep native styling available even if a private Compose binding fails.
        app.registerActivityLifecycleCallbacks(new Screens());
        ClassLoader loader = app.getClassLoader();
        SamsungPalette.install(loader, app.getResources(), version);
        RichBubblePalette.install(loader, version);
        ComposeGlass.install(app, loader, version);
    }

    static void reportBinding(String binding, Throwable failure) {
        String identity = failure instanceof ClassNotFoundException
                || failure instanceof NoSuchFieldException || failure instanceof NoSuchMethodException
                ? " — " + failure.getMessage() : "";
        XposedBridge.log("Prisme " + binding + " : " + failure.getClass().getSimpleName() + identity);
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

        @Override
        public void onActivityResumed(Activity activity) {
            if (active.containsKey(activity) || activity.getWindow() == null) {
                return;
            }
            try {
                ScreenStyle style = new ScreenStyle(activity.getWindow().getDecorView(),
                        activity.getClass().getName());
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
