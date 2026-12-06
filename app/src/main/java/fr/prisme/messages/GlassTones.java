package fr.prisme.messages;

import android.graphics.Color;

final class GlassTones {
    enum Surface {
        HEADER, COMPOSER, VOICE, ACTION, CONTROL, SUGGESTION
    }

    static final float[] BODY_STOPS = {0f, .22f, .56f, 1f};
    static final float[] RIM_STOPS = {0f, .29f, .68f, 1f};

    private GlassTones() {}

    static boolean dark(int nativeFill, boolean night) {
        return Color.alpha(nativeFill) < 128 ? night : Color.luminance(nativeFill) < .36f;
    }

    static int[] body(Surface surface, boolean dark) {
        switch (surface) {
            case VOICE:
                return dark ? new int[] {0xC9659AB2, 0xD33B657E, 0xDD29485E, 0xC9416377}
                        : new int[] {0xE2F8FDFF, 0xD6CEECF8, 0xDAA9D2E7, 0xD1C2DCEF};
            case ACTION:
                return dark ? new int[] {0xDE6798CA, 0xDF3C669A, 0xF02E4B78, 0xD3426289}
                        : new int[] {0xEBF7FDFF, 0xE2D7E9FF, 0xDDB9D4F5, 0xD1C5DAEF};
            case SUGGESTION:
                return dark ? new int[] {0xB34C6070, 0xCD293843, 0xD01C2730, 0xAB3C4B55}
                        : new int[] {0xE9FFFFFF, 0xD7F3F9FD, 0xDCE2EDF5, 0xCDEBF4FA};
            case CONTROL:
                return dark ? new int[] {0x8065798A, 0x7A384957, 0x84253241, 0x6B4C5F6F}
                        : new int[] {0xB9FFFFFF, 0xA8E9F3F8, 0xA7C9DDE9, 0x9DE1EDF4};
            case HEADER:
                return dark ? new int[] {0xC95A697B, 0xCF354253, 0xD9263140, 0xC0414F60}
                        : new int[] {0xF0FFFFFF, 0xDDECF4F9, 0xE1DDE9F1, 0xD4E8F0F6};
            case COMPOSER:
            default:
                return dark ? new int[] {0xC157697A, 0xD632404F, 0xDC202D3A, 0xBD435463}
                        : new int[] {0xEBFFFFFF, 0xDDF0F6FC, 0xDFDEEAF4, 0xD5E6F0F7};
        }
    }

    static int[] rim(Surface surface, boolean dark) {
        int top = surface == Surface.VOICE || surface == Surface.ACTION ? 0xD5E0F5FF : 0xA9E3F4FF;
        return dark ? new int[] {top, 0x2BBBD5EB, 0x1C96B7CD, 0x8AB1CADC}
                : new int[] {0xFFFFFFFF, 0x566C8BA9, 0x287593AD, 0xB8FFFFFF};
    }
}
