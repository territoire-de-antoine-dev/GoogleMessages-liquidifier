package fr.prisme.messages;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;

final class NativeShape {
    private NativeShape() {}

    static Drawable withMaterial(Drawable original, Drawable material) {
        if (!(original instanceof RippleDrawable)) {
            return material;
        }
        Drawable.ConstantState state = original.getConstantState();
        if (state == null) {
            return null;
        }
        RippleDrawable copy = (RippleDrawable) state.newDrawable().mutate();
        int content = -1;
        for (int i = 0; i < copy.getNumberOfLayers(); i++) {
            if (copy.getId(i) != android.R.id.mask) {
                if (content != -1) {
                    return null;
                }
                content = i;
            }
        }
        if (content == -1 || !isPlainShape(copy.getDrawable(content))) {
            return null;
        }
        copy.setDrawable(content, material);
        return copy;
    }

    static boolean isTextBubbleShape(Drawable background) {
        if (isPlainShape(background)) {
            return true;
        }
        if (background instanceof RippleDrawable) {
            RippleDrawable ripple = (RippleDrawable) background;
            int contentCount = 0;
            for (int i = 0; i < ripple.getNumberOfLayers(); i++) {
                if (ripple.getId(i) != android.R.id.mask) {
                    if (!isPlainShape(ripple.getDrawable(i))) {
                        return false;
                    }
                    contentCount++;
                }
            }
            return contentCount == 1;
        }
        return false;
    }

    private static boolean isPlainShape(Drawable background) {
        Drawable shape = background instanceof InsetDrawable
                ? ((InsetDrawable) background).getDrawable() : background;
        return shape instanceof GradientDrawable || shape instanceof ShapeDrawable
                || shape instanceof ColorDrawable
                || (shape != null && !shape.isStateful()
                && shape.getClass().getName().equals("com.google.android.material.shape.MaterialShapeDrawable"));
    }
}
