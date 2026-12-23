package com.mixiaoan.launcher;

final class Palette {
    final boolean dark;
    final int bgTop;
    final int bgBottom;
    final int surface;
    final int surfaceSoft;
    final int textPrimary;
    final int textSecondary;
    final int border;
    final int primary;
    final int primaryText;
    final int orange;
    final int iconTile;
    final int scrim;
    final int danger;
    final int glowOrange;
    final int glowBlue;

    private Palette(boolean dark) {
        this.dark = dark;
        if (dark) {
            bgTop = 0xFF0A1223;
            bgBottom = 0xFF12203D;
            surface = 0xFF15213A;
            surfaceSoft = 0xFF182642;
            textPrimary = 0xFFF0F4FF;
            textSecondary = 0xFF9FB0D0;
            border = 0xFF2A3954;
            primary = 0xFF4D76FF;
            primaryText = 0xFFFFFFFF;
            orange = 0xFFFF912B;
            iconTile = 0xFF1D2C4C;
            scrim = 0xC0000000;
            danger = 0xFFFF6B6B;
            glowOrange = 0x26FF912B;
            glowBlue = 0x2A4D76FF;
        } else {
            bgTop = 0xFFF5F7FB;
            bgBottom = 0xFFE7EEFF;
            surface = 0xFFFFFFFF;
            surfaceSoft = 0xFFEEF3FF;
            textPrimary = 0xFF101A3A;
            textSecondary = 0xFF5B6884;
            border = 0xFFE1E7F2;
            primary = 0xFF153FEF;
            primaryText = 0xFFFFFFFF;
            orange = 0xFFFF8300;
            iconTile = 0xFFF2F5FC;
            scrim = 0x99101830;
            danger = 0xFFE5484D;
            glowOrange = 0x33FF8300;
            glowBlue = 0x33153FEF;
        }
    }

    static Palette of(boolean dark) {
        return new Palette(dark);
    }
}
