package fr.prisme.messages;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.ShapeDrawable;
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
    private static final ColorStateList DARK_BLUE = ColorStateList.valueOf(0xFF005EC9);
    private static final ColorStateList LIGHT_BLUE = ColorStateList.valueOf(0xFFB7DDFF);
    private static final int MAX_VISITED_VIEWS = 640;

    private final int messageTextId;
    private final Map<View, AppliedTint> tinted = new IdentityHashMap<>();
    private final int[] listLocation = new int[2];
    private final int[] bubbleLocation = new int[2];
    private int visited;

    BubbleTint(int messageTextId) {
        this.messageTextId = messageTextId;
    }

    void update(ViewGroup list) {
        list.getLocationInWindow(listLocation);
        visited = 0;
        visit(list, list, 0);
        Iterator<Map.Entry<View, AppliedTint>> entries = tinted.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<View, AppliedTint> entry = entries.next();
            AppliedTint tint = entry.getValue();
            if (!tint.seen) {
                tint.restore(entry.getKey());
                entries.remove();
            } else {
                tint.seen = false;
            }
        }
    }

    void clear() {
        for (Map.Entry<View, AppliedTint> entry : tinted.entrySet()) {
            entry.getValue().restore(entry.getKey());
        }
        tinted.clear();
    }

    private void visit(View view, ViewGroup list, int depth) {
        if (depth > 20 || visited >= MAX_VISITED_VIEWS || view.getVisibility() != View.VISIBLE) {
            return;
        }
        visited++;
        if (view.getId() == messageTextId && view instanceof TextView && !(view instanceof EditText)) {
            tintTextBubble((TextView) view, list);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount() && visited < MAX_VISITED_VIEWS; i++) {
                visit(group.getChildAt(i), list, depth + 1);
            }
        }
    }

    private void tintTextBubble(TextView text, ViewGroup list) {
        View bubble = text;
        Drawable background = text.getBackground();
        ViewParent parent = text.getParent();
        if (background == null && parent instanceof ViewGroup && parent != list
                && ((ViewGroup) parent).getChildCount() == 1) {
            bubble = (ViewGroup) parent;
            background = bubble.getBackground();
        }
        if (!isTintable(background) || !isAtOutgoingEdge(bubble, list)) {
            return;
        }
        ColorStateList applied = readableBlue(text);
        if (applied == null) {
            return;
        }
        AppliedTint previous = tinted.get(bubble);
        ColorStateList original = bubble.getBackgroundTintList();
        if (previous != null && original == previous.applied) {
            if (previous.background == background && previous.applied == applied) {
                previous.seen = true;
                return;
            }
            original = previous.original;
        }
        if (original != null && original.isStateful()) {
            return;
        }
        AppliedTint tint = new AppliedTint(background, original, applied);
        bubble.setBackgroundTintList(applied);
        tinted.put(bubble, tint);
    }

    private boolean isAtOutgoingEdge(View bubble, ViewGroup list) {
        float density = list.getResources().getDisplayMetrics().density;
        if (bubble.getWidth() <= 0 || bubble.getWidth() >= list.getWidth() - 48 * density) {
            return false;
        }
        bubble.getLocationInWindow(bubbleLocation);
        int left = bubbleLocation[0] - listLocation[0] - list.getPaddingLeft();
        int right = list.getWidth() - list.getPaddingRight() - left
                - list.getPaddingLeft() - bubble.getWidth();
        boolean rtl = list.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int end = rtl ? left : right;
        int start = rtl ? right : left;
        return end >= -2 * density && end <= 32 * density && start - end >= 40 * density;
    }

    private static ColorStateList readableBlue(TextView text) {
        int color = text.getCurrentTextColor();
        if (Color.alpha(color) != 255 || text.getTextColors().isStateful() || hasInlineStyles(text)) {
            return null;
        }
        ColorStateList tone = Color.luminance(color) > 0.5f ? DARK_BLUE : LIGHT_BLUE;
        return contrast(color, tone.getDefaultColor()) >= 4.5 ? tone : null;
    }

    private static boolean hasInlineStyles(TextView text) {
        // Inspect only span metadata. Links and other inline styles keep their native palette.
        CharSequence value = text.getText();
        return value instanceof Spanned && ((Spanned) value).getSpans(
                0, value.length(), CharacterStyle.class).length != 0;
    }

    private static double contrast(int foreground, int background) {
        float foregroundLuminance = Color.luminance(foreground);
        float backgroundLuminance = Color.luminance(background);
        return (Math.max(foregroundLuminance, backgroundLuminance) + 0.05)
                / (Math.min(foregroundLuminance, backgroundLuminance) + 0.05);
    }

    private static boolean isTintable(Drawable drawable) {
        Drawable shape = drawable instanceof InsetDrawable
                ? ((InsetDrawable) drawable).getDrawable() : drawable;
        return shape instanceof GradientDrawable || shape instanceof ShapeDrawable;
    }

    private static final class AppliedTint {
        final Drawable background;
        final ColorStateList original;
        final ColorStateList applied;
        boolean seen = true;

        AppliedTint(Drawable background, ColorStateList original, ColorStateList applied) {
            this.background = background;
            this.original = original;
            this.applied = applied;
        }

        void restore(View bubble) {
            // The tint is a View property and can outlive a drawable swap during row recycling.
            if (bubble.getBackgroundTintList() == applied) {
                bubble.setBackgroundTintList(original);
            }
        }
    }
}
