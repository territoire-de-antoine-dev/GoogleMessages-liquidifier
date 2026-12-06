package fr.prisme.messages;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Spanned;
import android.text.style.CharacterStyle;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.EditText;
import android.widget.TextView;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

final class BubbleTint {
    private static final ColorStateList WHITE = ColorStateList.valueOf(0xFFF9FCFF);
    private static final ColorStateList INK = ColorStateList.valueOf(0xFF142435);
    private final Chrome chrome;
    private final Map<View, Bubble> styled = new IdentityHashMap<>();
    private final int[] listLocation = new int[2];
    private final int[] bubbleLocation = new int[2];
    private int visited;
    private boolean dark;
    private boolean rcs;

    BubbleTint(Chrome chrome) {
        this.chrome = chrome;
    }

    void update(ViewGroup list, boolean rcs) {
        this.rcs = rcs;
        dark = (list.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        list.getLocationInWindow(listLocation);
        visited = 0;
        visit(list, list, 0);
        Iterator<Map.Entry<View, Bubble>> entries = styled.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<View, Bubble> entry = entries.next();
            if (!entry.getValue().seen) {
                entry.getValue().restore(entry.getKey());
                entries.remove();
            } else {
                entry.getValue().seen = false;
            }
        }
    }

    void clear() {
        for (Map.Entry<View, Bubble> entry : styled.entrySet()) {
            entry.getValue().restore(entry.getKey());
        }
        styled.clear();
    }

    private void visit(View view, ViewGroup list, int depth) {
        if (depth > 20 || visited >= 620 || view.getVisibility() != View.VISIBLE) {
            return;
        }
        visited++;
        if (view instanceof TextView && !(view instanceof EditText)) {
            String name = chrome.name(view);
            if (name.equals("message_text") || name.equals("message_body")) {
                style((TextView) view, list);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount() && visited < 620; i++) {
                visit(group.getChildAt(i), list, depth + 1);
            }
        }
    }

    private void style(TextView text, ViewGroup list) {
        if (text.isSelected() || text.isActivated() || text.getTextColors().isStateful()
                || hasInlineStyles(text)) {
            return;
        }
        View bubble = text;
        for (int i = 0; i < 3 && bubble.getBackground() == null; i++) {
            ViewParent parent = bubble.getParent();
            if (!(parent instanceof ViewGroup) || parent == list
                    || ((ViewGroup) parent).getChildCount() != 1) {
                break;
            }
            bubble = (ViewGroup) parent;
        }
        float density = list.getResources().getDisplayMetrics().density;
        int side = side(bubble, list, density);
        Drawable original = bubble.getBackground();
        if (side == 0 || !NativeShape.isTextBubbleShape(original)) {
            return;
        }
        ColorStateList tint = bubble.getBackgroundTintList();
        if (tint != null && tint.isStateful()) {
            return;
        }
        boolean outgoing = side > 0;
        int variant = outgoing ? (rcs ? 1 : 2) : 0;
        boolean tailAtRight = outgoing != (list.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL);
        Bubble old = styled.get(bubble);
        if (old != null && original == old.material && old.variant == variant
                && old.dark == dark && old.tailAtRight == tailAtRight && old.label == text
                && text.getTextColors() == old.labelColor) {
            old.seen = true;
            return;
        }
        if (old != null) {
            old.restore(bubble);
            original = bubble.getBackground();
            tint = bubble.getBackgroundTintList();
        }
        int top;
        int bottom;
        int stroke;
        if (variant == 1) {
            top = 0xFF146BCD;
            bottom = 0xFF0951B5;
            stroke = 0x553F9EF9;
        } else if (dark) {
            top = variant == 2 ? 0xED35485E : 0xE82D3C4B;
            bottom = variant == 2 ? 0xF129394D : 0xED23303D;
            stroke = 0x406F8FAE;
        } else {
            top = variant == 2 ? 0xF8DDE9F5 : 0xF5EEF4F9;
            bottom = variant == 2 ? 0xF8D2E0EC : 0xF5E0EAF2;
            stroke = 0x457993AC;
        }
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {top, bottom});
        float r = 17 * density;
        float lowerLeft = (tailAtRight ? 17 : 6) * density;
        float lowerRight = (tailAtRight ? 6 : 17) * density;
        shape.setCornerRadii(new float[] {r, r, r, r, lowerRight, lowerRight, lowerLeft, lowerLeft});
        shape.setStroke(Math.max(1, Math.round(density * .55f)), stroke);
        ColorStateList color = (variant == 1 || dark) ? WHITE : INK;
        Drawable material = NativeShape.withMaterial(original, shape);
        if (material == null) {
            return;
        }
        Bubble patch = new Bubble(text, original, tint, material, color, variant, dark, tailAtRight);
        Chrome.setBackground(bubble, material);
        bubble.setBackgroundTintList(null);
        text.setTextColor(color);
        styled.put(bubble, patch);
    }

    private int side(View bubble, ViewGroup list, float dp) {
        if (bubble.getWidth() <= 0 || bubble.getWidth() >= list.getWidth() - 36 * dp) {
            return 0;
        }
        bubble.getLocationInWindow(bubbleLocation);
        int offset = bubbleLocation[0] - listLocation[0];
        int left = offset - list.getPaddingLeft();
        int right = list.getWidth() - list.getPaddingRight() - offset - bubble.getWidth();
        int end = list.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? left : right;
        int start = list.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? right : left;
        return end >= -2 * dp && end <= 38 * dp && start - end >= 32 * dp ? 1
                : start >= -2 * dp && start <= 64 * dp && end - start >= 32 * dp ? -1 : 0;
    }

    private static boolean hasInlineStyles(TextView text) {
        // Inspect span types only. Styled links, mentions and custom inline colors stay native.
        CharSequence value = text.getText();
        return value instanceof Spanned && ((Spanned) value).getSpans(
                0, value.length(), CharacterStyle.class).length != 0;
    }

    private static final class Bubble {
        final TextView label;
        final ColorStateList originalColor;
        final ColorStateList originalTint;
        final Drawable originalShape;
        final Drawable material;
        final ColorStateList labelColor;
        final int variant;
        final boolean dark;
        final boolean tailAtRight;
        boolean seen = true;

        Bubble(TextView label, Drawable originalShape, ColorStateList originalTint,
               Drawable material, ColorStateList labelColor, int variant, boolean dark,
               boolean tailAtRight) {
            this.label = label;
            this.originalColor = label.getTextColors();
            this.originalTint = originalTint;
            this.originalShape = originalShape;
            this.material = material;
            this.labelColor = labelColor;
            this.variant = variant;
            this.dark = dark;
            this.tailAtRight = tailAtRight;
        }

        void restore(View view) {
            if (view.getBackground() == material) {
                ColorStateList hostTint = view.getBackgroundTintList();
                Chrome.setBackground(view, originalShape);
                if (hostTint == null) {
                    view.setBackgroundTintList(originalTint);
                }
            }
            if (label.getTextColors() == labelColor) {
                label.setTextColor(originalColor);
            }
        }
    }
}
