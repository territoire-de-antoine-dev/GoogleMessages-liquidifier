package fr.prisme.messages;

import android.content.res.Resources;
import android.graphics.Color;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

final class SamsungPalette {
    private static final String COLOR_CLASS = "fcia";
    private static final int INCOMING_RCS = 4;
    private static final int ON_INCOMING_RCS = 5;
    private static final int OUTGOING_RCS_START = 6;
    private static final int OUTGOING_RCS_END = 7;
    private static final int ON_OUTGOING_RCS = 8;
    private static final int PARAMETER_COUNT = 13;

    private SamsungPalette() {}

    static void install(ClassLoader loader, Resources resources, long version) {
        if (version != 329729900 && version != 329729910) {
            return;
        }
        try {
            if (resources.getIdentifier("bugle_color_message_bubble_outgoing_rcs_gradient_start",
                    "color", MessagesModule.TARGET) == 0) {
                XposedBridge.log("Prisme " + version + " : ressource RCS absente");
                return;
            }
            Class<?> type = Class.forName(COLOR_CLASS, false, loader);
            int instanceFields = 0;
            for (Field field : type.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    if (field.getType() != long.class) {
                        XposedBridge.log("Prisme " + version + " : structure de palette différente");
                        return;
                    }
                    instanceFields++;
                }
            }
            if (instanceFields != PARAMETER_COUNT || type.getDeclaredMethod("toString").getReturnType() != String.class) {
                XposedBridge.log("Prisme " + version + " : structure de palette différente");
                return;
            }
            Class<?>[] signature = new Class<?>[PARAMETER_COUNT];
            Arrays.fill(signature, long.class);
            Constructor<?> constructor = type.getDeclaredConstructor(signature);
            constructor.setAccessible(true);
            if (!matchesLayout(constructor)) {
                XposedBridge.log("Prisme " + version + " : signature de palette non reconnue");
                return;
            }
            XposedBridge.hookMethod(constructor, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    applyRcs(param.args);
                }
            });
            XposedBridge.log("Prisme " + version + " : palette Compose RCS reconnue");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            MessagesModule.reportBinding(version + " palette Compose", unavailable);
        }
    }

    private static boolean matchesLayout(Constructor<?> constructor) throws ReflectiveOperationException {
        Object[] probe = new Object[PARAMETER_COUNT];
        Arrays.fill(probe, srgb(Color.BLACK));
        probe[INCOMING_RCS] = srgb(Color.YELLOW);
        probe[ON_INCOMING_RCS] = srgb(Color.CYAN);
        probe[OUTGOING_RCS_START] = srgb(Color.RED);
        probe[OUTGOING_RCS_END] = srgb(Color.GREEN);
        probe[ON_OUTGOING_RCS] = srgb(Color.BLUE);
        return hasKnownSlots(constructor.newInstance(probe).toString());
    }

    static boolean hasKnownSlots(String description) {
        return description.startsWith("AbcBubbleColors(incomingXms=")
                && description.contains(", incomingRcs=Color(1.0, 1.0, 0.0, 1.0, ")
                && description.contains(", onIncomingRcs=Color(0.0, 1.0, 1.0, 1.0, ")
                && description.contains(", outgoingRcsStart=Color(1.0, 0.0, 0.0, 1.0, ")
                && description.contains(", outgoingRcsEnd=Color(0.0, 1.0, 0.0, 1.0, ")
                && description.contains(", onOutgoingRcs=Color(0.0, 0.0, 1.0, 1.0, ");
    }

    static void applyRcs(Object[] arguments) {
        long foreground = (Long) arguments[ON_INCOMING_RCS];
        if ((foreground & 0xFFFFFFFFL) == 0) {
            int argb = (int) (foreground >>> 32);
            if (Color.alpha(argb) == 255) {
                float luminance = Color.luminance(argb);
                if (luminance >= .62f) {
                    arguments[INCOMING_RCS] = srgb(0xED263645);
                } else if (luminance <= .16f) {
                    arguments[INCOMING_RCS] = srgb(0xF5E9F1F8);
                }
            }
        }
        arguments[OUTGOING_RCS_START] = srgb(0xFF146BCD);
        arguments[OUTGOING_RCS_END] = srgb(0xFF0951B5);
        arguments[ON_OUTGOING_RCS] = srgb(0xFFF9FCFF);
    }

    private static long srgb(int argb) {
        return ((long) argb) << 32;
    }
}
