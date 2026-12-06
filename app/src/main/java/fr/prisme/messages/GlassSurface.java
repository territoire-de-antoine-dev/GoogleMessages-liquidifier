package fr.prisme.messages;

import android.annotation.TargetApi;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.widget.ImageView;

final class GlassSurface extends Drawable {
    enum Role {
        HEADER(18, 5, 3), DOCK(23, 0, 0), SEARCH(16, 2, 2),
        MENU(20, 1, 1), REACTIONS(22, 1, 1), ACTION(16, 0, 0), INBOX_ROW(14, 4, 2);

        final int radius;
        final int horizontalInset;
        final int verticalInset;

        Role(int radius, int horizontalInset, int verticalInset) {
            this.radius = radius;
            this.horizontalInset = horizontalInset;
            this.verticalInset = verticalInset;
        }
    }

    final Role role;
    final boolean dark;
    private final float density;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lens = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF plate = new RectF();
    private final RectF rim = new RectF();
    private final RectF shadowBounds = new RectF();
    private float radius;
    private Bitmap wallpaper;
    private final Matrix bitmapToLocal = new Matrix();
    private final BitmapLensSource lensSource = new BitmapLensSource();
    private boolean hasLens;
    private boolean lensUnavailable;

    GlassSurface(Role role, boolean dark, float density) {
        this.role = role;
        this.dark = dark;
        this.density = density;
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1, density * 0.8f));
        shadow.setColor(dark ? 0x4D000611 : 0x20142D4B);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        plate.set(bounds);
        plate.inset(role.horizontalInset * density, role.verticalInset * density);
        if (plate.isEmpty()) {
            return;
        }
        radius = Math.min(role.radius * density, plate.height() / 2f);
        rim.set(plate);
        rim.inset(edge.getStrokeWidth() / 2, edge.getStrokeWidth() / 2);
        shadowBounds.set(plate);
        shadowBounds.top += density;
        shadowBounds.bottom += density;
        int[] body = role == Role.INBOX_ROW
                ? (dark ? new int[] {0xFF202C3A, 0xFF1C2734} : new int[] {0xFFF9FCFF, 0xFFF2F7FC})
                : role == Role.ACTION
                ? (dark ? new int[] {0xFF2C5773, 0xFF192F49} : new int[] {0xFFDCEFFF, 0xFFACC9E4})
                : (dark ? new int[] {0xF2314459, 0xF01C2A3B, 0xF0122031}
                        : new int[] {0xF8FFFFFF, 0xF1EAF2F9, 0xF4D6E4F0});
        fill.setShader(new LinearGradient(plate.left, plate.top, plate.left, plate.bottom,
                body, null, Shader.TileMode.CLAMP));
        int[] highlights = dark ? new int[] {0xB8B8DDFF, 0x19B8DDFF, 0x5C74AAE2}
                : new int[] {0xF8FFFFFF, 0x28738CA3, 0x8BFFFFFF};
        edge.setShader(new LinearGradient(plate.left, plate.top, plate.left, plate.bottom,
                highlights, new float[] {0f, .50f, 1f}, Shader.TileMode.CLAMP));
        configureLens();
    }

    void setBackdrop(ImageView source, int surfaceX, int surfaceY, int[] sourcePosition) {
        Bitmap candidate = lensSource.read(source, surfaceX, surfaceY, sourcePosition);
        if (candidate == wallpaper && (candidate == null || bitmapToLocal.equals(lensSource.matrix))) {
            return;
        }
        wallpaper = candidate;
        bitmapToLocal.set(lensSource.matrix);
        configureLens();
        invalidateSelf();
    }

    private void configureLens() {
        hasLens = false;
        if (wallpaper == null || wallpaper.isRecycled() || plate.isEmpty()
                || lensUnavailable || Build.VERSION.SDK_INT < 33 || role == Role.ACTION) {
            return;
        }
        try {
            LensApi33.apply(lens, wallpaper, bitmapToLocal, plate, radius, density, dark);
            hasLens = true;
        } catch (RuntimeException unavailable) {
            lensUnavailable = true;
            lens.setShader(null);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (plate.isEmpty()) {
            return;
        }
        if (role.horizontalInset > 0 && role != Role.INBOX_ROW) {
            canvas.drawRoundRect(shadowBounds, radius, radius, shadow);
        }
        canvas.drawRoundRect(plate, radius, radius,
                hasBackdropLens() && canvas.isHardwareAccelerated() ? lens : fill);
        canvas.drawRoundRect(rim, radius, radius, edge);
    }

    boolean hasBackdropLens() {
        return hasLens;
    }

    @Override
    public void getOutline(Outline outline) {
        Rect bounds = getBounds();
        outline.setRoundRect(bounds, radius);
        outline.setAlpha(0f);
    }

    @Override
    public void setAlpha(int alpha) {
        fill.setAlpha(alpha);
        edge.setAlpha(alpha);
        lens.setAlpha(alpha);
        shadow.setAlpha(alpha * (dark ? 77 : 32) / 255);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        fill.setColorFilter(filter);
        edge.setColorFilter(filter);
        lens.setColorFilter(filter);
        invalidateSelf();
    }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    private static final class BitmapLensSource {
        final Matrix matrix = new Matrix();

        Bitmap read(ImageView source, int surfaceX, int surfaceY, int[] location) {
            if (source == null || !(source.getDrawable() instanceof BitmapDrawable)) {
                return null;
            }
            BitmapDrawable drawable = (BitmapDrawable) source.getDrawable();
            Bitmap image = drawable.getBitmap();
            Rect bounds = drawable.getBounds();
            if (image == null || image.isRecycled() || bounds.isEmpty()) {
                return null;
            }
            source.getLocationInWindow(location);
            matrix.setScale(bounds.width() / (float) image.getWidth(),
                    bounds.height() / (float) image.getHeight());
            matrix.postTranslate(bounds.left, bounds.top);
            matrix.postConcat(source.getImageMatrix());
            matrix.postTranslate(location[0] + source.getPaddingLeft() - surfaceX,
                    location[1] + source.getPaddingTop() - surfaceY);
            return image;
        }
    }

    @TargetApi(33)
    private static final class LensApi33 {
        private static final String PROGRAM =
                "uniform shader backdrop;"
                + "uniform float4 plate;"
                + "uniform float radius;"
                + "uniform float dp;"
                + "uniform float dark;"
                + "half4 main(float2 p) {"
                + "  float2 center = (plate.xy + plate.zw) * 0.5;"
                + "  float2 inner = (plate.zw - plate.xy) * 0.5 - radius;"
                + "  float2 q = abs(p - center) - inner;"
                + "  float signedDistance = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;"
                + "  float band = 1.0 - smoothstep(0.0, 10.0 * dp, -signedDistance);"
                + "  float2 normal = normalize(p - clamp(p, center - inner, center + inner)"
                + "                            + float2(0.001));"
                + "  float2 uv = p - normal * (5.0 * dp * band * band);"
                + "  half3 filtered = backdrop.eval(uv).rgb;"
                + "  float height = clamp((p.y - plate.y) / (plate.w - plate.y), 0.0, 1.0);"
                + "  half3 light = mix(half3(0.98, 0.995, 1.0), half3(0.82, 0.89, 0.96), height);"
                + "  half3 shade = mix(half3(0.19, 0.27, 0.37), half3(0.065, 0.105, 0.17), height);"
                + "  half3 base = mix(light, shade, dark);"
                + "  half3 glass = mix(base, filtered, 0.14 + 0.13 * band);"
                + "  return half4(glass, 1.0);"
                + "}";

        static void apply(Paint paint, Bitmap bitmap, Matrix transform, RectF bounds,
                          float radius, float density, boolean dark) {
            RuntimeShader program = paint.getShader() instanceof RuntimeShader
                    ? (RuntimeShader) paint.getShader() : new RuntimeShader(PROGRAM);
            BitmapShader source = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            source.setLocalMatrix(transform);
            program.setInputShader("backdrop", source);
            program.setFloatUniform("plate", bounds.left, bounds.top, bounds.right, bounds.bottom);
            program.setFloatUniform("radius", radius);
            program.setFloatUniform("dp", density);
            program.setFloatUniform("dark", dark ? 1f : 0f);
            paint.setShader(program);
        }
    }
}
