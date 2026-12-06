package fr.prisme.messages;

import android.app.Application;
import android.content.res.Configuration;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

import static fr.prisme.messages.GlassTones.Surface;

final class ComposeGlass {
    private static final String PREVIOUS = "fr.prisme.messages.surface";
    private static final String HEADER_REPLACED = "fr.prisme.messages.header_replaced";
    private final Application app;
    private final ClassLoader loader;
    private final long version;
    private final ThreadLocal<Scope> active = new ThreadLocal<>();
    private final EnumSet<Surface> rendered = EnumSet.noneOf(Surface.class);
    private final EnumSet<Surface> issues = EnumSet.noneOf(Surface.class);
    private final EnumMap<Surface, Stops> dark = new EnumMap<>(Surface.class);
    private final EnumMap<Surface, Stops> light = new EnumMap<>(Surface.class);
    private final Method solidBackground;
    private final Method brushBackground;
    private final Method then;
    private final Constructor<?> gradient;
    private final Constructor<?> color;
    private final Constructor<?> border;
    private final Object circle;
    private final Object rectangle;
    private final Object headerShape;

    static void install(Application app, ClassLoader loader, long version) {
        if (version != 329729900 && version != 329729910) {
            XposedBridge.log("Prisme " + version + " : aucun profil Compose identifié");
            return;
        }
        try {
            ComposeGlass glass = new ComposeGlass(app, loader, version);
            glass.register();
            XposedBridge.log("Prisme " + version + " : matériau Compose enregistré");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            MessagesModule.reportBinding(version + " matériau Compose", unavailable);
        }
    }

    private ComposeGlass(Application app, ClassLoader loader, long version) throws ReflectiveOperationException {
        this.app = app;
        this.loader = loader;
        this.version = version;
        solidBackground = method("fct", "a", "mli", "mli", long.class, "muu");
        brushBackground = method("fct", "b", "mli", "mli", "msw", "muu", float.class, int.class);
        then = method("mli", "a", "mli", "mli");
        gradient = ctor("mtz", List.class, List.class, long.class, long.class);
        color = ctor("mtd", long.class);
        border = ctor("fda", float.class, type("msw"), type("muu"));
        circle = field("gvc", "a", "gva").get(null);
        rectangle = field("muo", "a", "muu").get(null);
        headerShape = method("gvc", "b", "gva", float.class).invoke(null, 18f);

        Object empty = field("mli", "h", "mle").get(null);
        Stops sample = stops(Surface.COMPOSER, true);
        Object probe = gradient(sample.bodyColors, sample.bodyPositions);
        if (!type("msw").isInstance(probe) || !probe.toString().startsWith("LinearGradient(colors=")
                || !Modifier.isStatic(solidBackground.getModifiers())
                || !Modifier.isStatic(brushBackground.getModifiers())
                || !type("mli").isInstance(material(empty, circle, Surface.COMPOSER, true))) {
            throw new NoSuchMethodException("Compose background profile");
        }
    }

    private void register() {
        XC_MethodHook paintBackground = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                Scope scope = active.get();
                long original = (Long) param.args[1];
                if (!canReplace(scope, original)) {
                    return;
                }
                Object shape = param.args.length == 2 ? rectangle : param.args[2];
                if (shape == rectangle && scope.surface != Surface.COMPOSER) {
                    shape = circle;
                }
                scope.remaining--;
                boolean night = GlassTones.dark((int) (original >>> 32), isNight());
                try {
                    param.setResult(material(param.args[0], shape, scope.surface, night));
                    report(scope.surface);
                } catch (ReflectiveOperationException | RuntimeException unavailable) {
                    reportIssue(scope.surface, unavailable);
                }
            }
        };
        XposedBridge.hookMethod(solidBackground, paintBackground);
        try {
            XposedBridge.hookMethod(method("fct", "c", "mli", "mli", long.class), paintBackground);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            reportIssue(Surface.VOICE, unavailable);
        }

        installSurfaceBackground();
        scope(Surface.COMPOSER, "avsr", "l", "eytk", int.class, "hgyr", boolean.class, "mli", "lrv", int.class);
        scope(Surface.COMPOSER, "avsr", "k", "avsw", "mli", "lrv", int.class);
        scope(Surface.COMPOSER, "avsr", "o", "avsw", "eytk", boolean.class, String.class, int.class,
                "hgyr", boolean.class, "mli", "lrv", int.class);
        scope(Surface.COMPOSER, "eyrs", "b", "eypk", int.class, float.class, "lrv", int.class);
        scope(Surface.COMPOSER, "eytf", "a", "eytg", "mtd", boolean.class, "lrv", int.class);
        scope(Surface.ACTION, "eyvk", "f", "eypr", "eyqg", int.class, float.class, "luv", "lrv", int.class);
        scope(Surface.ACTION, "eyvv", "b", "eysq", int.class, float.class, "lrv", int.class);
        scope(Surface.SUGGESTION, "fccr", "b", "fcfc", "mli", "lrv", int.class);
        scope(Surface.SUGGESTION, "fccr", "c", "fcfc", "mli", "ezj", "lrv", int.class);
        scope(Surface.SUGGESTION, "fccr", "e", "fcfc", "mli", "ezj", "lrv", int.class);
        installChips();
        installComposerRow();
        installActions();
        installHeader();
    }

    private static boolean canReplace(Scope scope, long original) {
        return scope != null && scope.remaining != 0 && scope.surface != Surface.HEADER
                && (original & 0xFFFFFFFFL) == 0
                && (scope.allowTransparent || (original >>> 56) >= 128);
    }

    private void installSurfaceBackground() {
        try {
            Method surface = method("jqo", "a", "mli", "mli", "muu", long.class, "fde", float.class);
            XposedBridge.hookMethod(surface, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Scope scope = active.get();
                    long nativeFill = (Long) param.args[2];
                    if (!canReplace(scope, nativeFill)) {
                        return;
                    }
                    try {
                        Object glass = material(param.args[0], param.args[1], scope.surface,
                                GlassTones.dark((int) (nativeFill >>> 32), isNight()));
                        scope.remaining--;
                        param.args[0] = glass;
                        param.args[2] = 0L;
                        report(scope.surface);
                    } catch (ReflectiveOperationException | RuntimeException unavailable) {
                        reportIssue(scope.surface, unavailable);
                    }
                }
            });
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            reportIssue(Surface.COMPOSER, unavailable);
        }
    }

    private void installComposerRow() {
        try {
            Method row = method("eyvk", "d", void.class, "eypr", "eysv", "eyqg", boolean.class,
                    int.class, float.class, "mql", "eytj", boolean.class, "lrv", int.class);
            Method height = method("gci", "f", "mli", "mli", float.class, float.class);
            XposedBridge.hookMethod(row, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Scope scope = new Scope(Surface.COMPOSER, false);
                    scope.composerRow = true;
                    enter(param, scope);
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    leave(param);
                }
            });
            XposedBridge.hookMethod(height, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Scope scope = active.get();
                    if (scope == null || !scope.composerRow || scope.remaining == 0 || param.hasThrowable()) {
                        return;
                    }
                    try {
                        scope.remaining--;
                        param.setResult(material(param.getResult(), circle, Surface.COMPOSER, isNight()));
                        report(Surface.COMPOSER);
                    } catch (ReflectiveOperationException | RuntimeException unavailable) {
                        reportIssue(Surface.COMPOSER, unavailable);
                    }
                }
            });
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            reportIssue(Surface.COMPOSER, unavailable);
        }
    }

    private void installChips() {
        try {
            Method chip = method("isk", "a", void.class, "hgyg", "mli", boolean.class, "muu", "ire",
                    "irj", "fde", "gbo", "hgyw", "lrv", int.class, int.class);
            Constructor<?> colors = ctor("ire", long.class, long.class, long.class, long.class);
            Field enabledFill = field("ire", "a", long.class);
            Field enabledInk = field("ire", "b", long.class);
            Field disabledFill = field("ire", "c", long.class);
            Field disabledInk = field("ire", "d", long.class);
            XposedBridge.hookMethod(chip, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Scope scope = active.get();
                    if (scope == null || scope.surface != Surface.SUGGESTION || scope.remaining == 0
                            || param.args[1] == null || param.args[3] == null || param.args[4] == null) {
                        return;
                    }
                    try {
                        Object originalColors = param.args[4];
                        long fill = ((Boolean) param.args[2] ? enabledFill : disabledFill).getLong(originalColors);
                        Object glass = material(param.args[1], param.args[3], Surface.SUGGESTION,
                                GlassTones.dark((int) (fill >>> 32), isNight()));
                        Object transparentFill = colors.newInstance(0L, enabledInk.getLong(originalColors),
                                0L, disabledInk.getLong(originalColors));
                        scope.remaining--;
                        param.args[1] = glass;
                        param.args[4] = transparentFill;
                        param.args[6] = null;
                        report(Surface.SUGGESTION);
                    } catch (ReflectiveOperationException | RuntimeException unavailable) {
                        reportIssue(Surface.SUGGESTION, unavailable);
                    }
                }
            });
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            reportIssue(Surface.SUGGESTION, unavailable);
        }
    }

    private void installActions() {
        try {
            Method icon = method("eypf", "h", void.class, "eyqb", "eyqg", "eytj", "mli",
                    "luv", boolean.class, int.class, float.class, "lrv", int.class, int.class);
            if (!type("eyqb").isEnum()) {
                return;
            }
            XposedBridge.hookMethod(icon, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Enum<?> button = (Enum<?>) param.args[0];
                    Surface surface = button != null && button.name().equals("VOICE") ? Surface.VOICE : Surface.CONTROL;
                    enter(param, new Scope(surface, true));
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    leave(param);
                }
            });
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            reportIssue(Surface.VOICE, unavailable);
        }
    }

    private void installHeader() {
        try {
            Method header = method("alwc", "a", void.class, "fhbb", "mli", "alww", "lrv", int.class);
            Method render = method("flob", "a", void.class, "hgyv", "mli", "hgyv", "hgyw",
                    float.class, "gcz", "jzs", "jzw", "lrv", int.class, int.class);
            Constructor<?> colors = ctor("jzs", long.class, long.class, long.class, long.class, long.class, long.class);
            Field[] roles = new Field[6];
            for (int i = 0; i < roles.length; i++) {
                roles[i] = field("jzs", String.valueOf((char) ('a' + i)), long.class);
            }
            hookScope(header, Surface.HEADER);
            XposedBridge.hookMethod(render, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Scope scope = active.get();
                    if (scope == null || scope.surface != Surface.HEADER || scope.remaining == 0
                            || param.args[1] == null || param.args[6] == null) {
                        return;
                    }
                    try {
                        Object originalColors = param.args[6];
                        long fill = roles[0].getLong(originalColors);
                        Object glass = material(param.args[1], headerShape, Surface.HEADER,
                                GlassTones.dark((int) (fill >>> 32), isNight()));
                        Object transparentFill = colors.newInstance(0L, 0L,
                                roles[2].getLong(originalColors), roles[3].getLong(originalColors),
                                roles[4].getLong(originalColors), roles[5].getLong(originalColors));
                        scope.remaining--;
                        param.args[1] = glass;
                        param.args[6] = transparentFill;
                        param.setObjectExtra(HEADER_REPLACED, Boolean.TRUE);
                    } catch (ReflectiveOperationException | RuntimeException unavailable) {
                        reportIssue(Surface.HEADER, unavailable);
                    }
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!param.hasThrowable() && param.getObjectExtra(HEADER_REPLACED) == Boolean.TRUE) {
                        report(Surface.HEADER);
                    }
                }
            });
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            reportIssue(Surface.HEADER, unavailable);
        }
    }

    private void scope(Surface surface, String owner, String name, Object... signature) {
        try {
            hookScope(method(owner, name, void.class, signature), surface);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            reportIssue(surface, unavailable);
        }
    }

    private void hookScope(Method method, Surface surface) {
        XposedBridge.hookMethod(method, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                enter(param, new Scope(surface, false));
            }

            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                leave(param);
            }
        });
    }

    private void enter(XC_MethodHook.MethodHookParam param, Scope next) {
        param.setObjectExtra(PREVIOUS, active.get());
        active.set(next);
    }

    private void leave(XC_MethodHook.MethodHookParam param) {
        Scope previous = (Scope) param.getObjectExtra(PREVIOUS);
        if (previous == null) {
            active.remove();
        } else {
            active.set(previous);
        }
    }

    private Object material(Object modifier, Object shape, Surface surface, boolean night)
            throws ReflectiveOperationException {
        Stops stops = stops(surface, night);
        Object bodyBrush = gradient(stops.bodyColors, stops.bodyPositions);
        Object edgeBrush = gradient(stops.edgeColors, stops.edgePositions);
        Object background = brushBackground.invoke(null, modifier, bodyBrush, shape, 1f, 0);
        Object outline = border.newInstance(surface == Surface.CONTROL ? .65f : .85f, edgeBrush, shape);
        return then.invoke(background, outline);
    }

    private Stops stops(Surface surface, boolean night) throws ReflectiveOperationException {
        EnumMap<Surface, Stops> map = night ? dark : light;
        Stops value = map.get(surface);
        if (value == null) {
            value = new Stops(boxColors(GlassTones.body(surface, night)), boxFloats(GlassTones.BODY_STOPS),
                    boxColors(GlassTones.rim(surface, night)), boxFloats(GlassTones.RIM_STOPS));
            map.put(surface, value);
        }
        return value;
    }

    private List<Object> boxColors(int[] colors) throws ReflectiveOperationException {
        List<Object> list = new ArrayList<>(colors.length);
        for (int argb : colors) {
            list.add(color.newInstance(((long) argb) << 32));
        }
        return list;
    }

    private static List<Float> boxFloats(float[] stops) {
        List<Float> list = new ArrayList<>(stops.length);
        for (float stop : stops) {
            list.add(stop);
        }
        return list;
    }

    private Object gradient(List<Object> colors, List<Float> stops) throws ReflectiveOperationException {
        long bottomRight = ((long) Float.floatToRawIntBits(Float.POSITIVE_INFINITY) << 32)
                | (Float.floatToRawIntBits(Float.POSITIVE_INFINITY) & 0xFFFFFFFFL);
        return gradient.newInstance(colors, stops, 0L, bottomRight);
    }

    private boolean isNight() {
        return (app.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private void report(Surface surface) {
        if (rendered.add(surface)) {
            XposedBridge.log("Prisme " + version + " : verre Compose " + surface.name());
        }
    }

    private void reportIssue(Surface surface, Throwable error) {
        if (issues.add(surface)) {
            MessagesModule.reportBinding(version + " " + surface.name(), error);
        }
    }

    private Class<?> type(Object value) throws ClassNotFoundException {
        return value instanceof Class<?> ? (Class<?>) value : Class.forName((String) value, false, loader);
    }

    private Constructor<?> ctor(String owner, Class<?>... arguments) throws ReflectiveOperationException {
        Constructor<?> constructor = type(owner).getDeclaredConstructor(arguments);
        constructor.setAccessible(true);
        return constructor;
    }

    private Method method(String owner, String name, Object result, Object... signature)
            throws ReflectiveOperationException {
        Class<?>[] arguments = new Class<?>[signature.length];
        for (int i = 0; i < signature.length; i++) {
            arguments[i] = type(signature[i]);
        }
        Method method = type(owner).getDeclaredMethod(name, arguments);
        if (method.getReturnType() != type(result)) {
            throw new NoSuchMethodException(owner + "." + name);
        }
        method.setAccessible(true);
        return method;
    }

    private Field field(String owner, String name, Object result) throws ReflectiveOperationException {
        Field field = type(owner).getDeclaredField(name);
        if (field.getType() != type(result)) {
            throw new NoSuchFieldException(owner + "." + name);
        }
        field.setAccessible(true);
        return field;
    }

    private static final class Scope {
        final Surface surface;
        final boolean allowTransparent;
        boolean composerRow;
        int remaining = 1;

        Scope(Surface surface, boolean allowTransparent) {
            this.surface = surface;
            this.allowTransparent = allowTransparent;
        }
    }

    private static final class Stops {
        final List<Object> bodyColors;
        final List<Float> bodyPositions;
        final List<Object> edgeColors;
        final List<Float> edgePositions;

        Stops(List<Object> bodyColors, List<Float> bodyPositions, List<Object> edgeColors, List<Float> edgePositions) {
            this.bodyColors = bodyColors;
            this.bodyPositions = bodyPositions;
            this.edgeColors = edgeColors;
            this.edgePositions = edgePositions;
        }
    }
}
