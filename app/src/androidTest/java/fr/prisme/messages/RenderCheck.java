package fr.prisme.messages;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.widget.ImageView;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

public final class RenderCheck extends Instrumentation {
    @Override
    public void onCreate(Bundle arguments) {
        start();
    }

    @Override
    public void onStart() {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        runOnMainSync(() -> {
            try {
                verify();
            } catch (RuntimeException | AssertionError error) {
                failure.set(error);
            }
        });
        Bundle result = new Bundle();
        if (failure.get() == null) {
            result.putString("stream", "Prisme rendering checks passed");
            finish(Activity.RESULT_OK, result);
        } else {
            result.putString("stream", "Prisme rendering checks failed: " + failure.get());
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void verify() {
        Bitmap pixels = Bitmap.createBitmap(360, 64, Bitmap.Config.ARGB_8888);
        GlassSurface glass = new GlassSurface(GlassSurface.Role.HEADER, true, 1f);
        glass.setBounds(0, 0, 360, 64);
        glass.draw(new Canvas(pixels));
        int centerAlpha = Color.alpha(pixels.getPixel(180, 32));
        require(centerAlpha >= 175 && centerAlpha < 255, "glass must fill the centre and transmit the backdrop");
        require(Color.alpha(pixels.getPixel(0, 0)) == 0, "glass must keep its outer margin");
        require(pixels.getPixel(180, 14) != pixels.getPixel(180, 49), "glass must shade the surface");

        ImageView source = new ImageView(getTargetContext());
        BitmapDrawable backdrop = new BitmapDrawable(getTargetContext().getResources(), pixels);
        source.setImageDrawable(backdrop);
        source.layout(0, 0, 360, 64);
        glass.setBackdrop(source, 0, 0, new int[2]);
        require(glass.hasBackdropLens(), "AGSL must compile and accept the native bitmap");
        glass.setBackdrop(null, 0, 0, new int[2]);
        require(!glass.hasBackdropLens(), "removing a wallpaper must restore the fallback");

        require(ScreenStyle.isRcsHint("Message RCS"), "French RCS placeholder");
        require(ScreenStyle.isRcsHint("RCS message"), "English RCS placeholder");
        require(!ScreenStyle.isRcsHint("Message SMS"), "SMS cannot take the RCS palette");

        Object[] colors = new Object[13];
        long nativeColor = 0xFFFFFFFF00000000L;
        Arrays.fill(colors, nativeColor);
        SamsungPalette.applyRcs(colors);
        require(colors[2].equals(nativeColor) && colors[3].equals(nativeColor),
                "outgoing SMS colors must survive the Compose palette");
        require(colors[6].equals(0xFF146BCD00000000L) && colors[7].equals(0xFF0951B500000000L),
                "outgoing RCS must receive the cobalt gradient");
        require(colors[9].equals(nativeColor) && colors[10].equals(nativeColor),
                "selection colors must survive the Compose palette");

        for (GlassTones.Surface surface : GlassTones.Surface.values()) {
            int[] darkFill = GlassTones.body(surface, true);
            int[] lightFill = GlassTones.body(surface, false);
            require(darkFill.length == GlassTones.BODY_STOPS.length, "each glass layer must have a complete gradient");
            require(GlassTones.rim(surface, false).length == GlassTones.RIM_STOPS.length,
                    "each glass layer must have a complete rim");
            require(Color.alpha(darkFill[1]) < 255 && Color.alpha(lightFill[1]) < 255,
                    "each control must transmit its background in both themes");
        }
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
