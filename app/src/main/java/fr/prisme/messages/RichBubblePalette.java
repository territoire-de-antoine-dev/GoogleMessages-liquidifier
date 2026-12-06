package fr.prisme.messages;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

final class RichBubblePalette {
    private RichBubblePalette() {}

    static void install(ClassLoader loader, long version) {
        if (version != 329729900 && version != 329729910) {
            return;
        }
        try {
            Class<?> data = Class.forName("fchp", false, loader);
            Class<?> composer = Class.forName("lrv", false, loader);
            Class<?> bubbleColors = Class.forName("fchm", false, loader);
            Class<?> renderer = Class.forName("fchx", false, loader);
            Class<?> composeColor = Class.forName("mtd", false, loader);
            if (!data.isInterface()) {
                return;
            }
            Method outgoing = data.getDeclaredMethod("h");
            Method rich = data.getDeclaredMethod("j");
            Method palette = renderer.getDeclaredMethod("h", data, composer);
            if (outgoing.getReturnType() != boolean.class || rich.getReturnType() != boolean.class
                    || palette.getReturnType() != bubbleColors) {
                return;
            }
            outgoing.setAccessible(true);
            rich.setAccessible(true);
            palette.setAccessible(true);
            Constructor<?> boxedColor = composeColor.getDeclaredConstructor(long.class);
            boxedColor.setAccessible(true);
            Object blueStart = boxedColor.newInstance(0xFF146BCD00000000L);
            Object blueEnd = boxedColor.newInstance(0xFF0951B500000000L);
            List<Object> cobalt = Arrays.asList(blueStart, blueEnd);
            Constructor<?> replacement = bubbleColors.getDeclaredConstructor(List.class, long.class,
                    long.class, List.class, long.class, long.class, long.class, long.class);
            replacement.setAccessible(true);
            Field[] fields = new Field[8];
            for (int i = 0; i < fields.length; i++) {
                fields[i] = bubbleColors.getDeclaredField(String.valueOf((char) ('a' + i)));
                if (fields[i].getType() != (i == 0 || i == 3 ? List.class : long.class)) {
                    return;
                }
                fields[i].setAccessible(true);
            }
            Object sample = replacement.newInstance(cobalt, 0xFFF9FCFF00000000L,
                    0xFFDCEFFF00000000L, cobalt, 0L, 0L, 0L, 0L);
            String description = sample.toString();
            if (!description.startsWith("TextualBubbleColorData(normalBackgroundColor=")
                    || !description.contains(", normalTextColor=")
                    || !description.contains(", highlightedBackgroundColors=")) {
                return;
            }
            XposedBridge.hookMethod(palette, new XC_MethodHook() {
                private boolean diagnosed;

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object original = param.getResult();
                    if (param.hasThrowable() || original == null) {
                        return;
                    }
                    try {
                        Object messageStyle = param.args[0];
                        if (!Boolean.TRUE.equals(outgoing.invoke(messageStyle))
                                || !Boolean.TRUE.equals(rich.invoke(messageStyle))) {
                            return;
                        }
                        param.setResult(replacement.newInstance(cobalt, 0xFFF9FCFF00000000L,
                                0xFFDCEFFF00000000L, fields[3].get(original),
                                fields[4].getLong(original), fields[5].getLong(original),
                                fields[6].getLong(original), fields[7].getLong(original)));
                        if (!diagnosed) {
                            diagnosed = true;
                            XposedBridge.log("Prisme " + version + " : bleu appliqué aux bulles riches sortantes");
                        }
                    } catch (ReflectiveOperationException | RuntimeException unavailable) {
                        if (!diagnosed) {
                            diagnosed = true;
                            XposedBridge.log("Prisme " + version + " : palette riche conservée");
                        }
                    }
                }
            });
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            MessagesModule.reportBinding(version + " palette de bulles riches", unavailable);
        }
    }
}
