package dev.glass.client;

import net.minecraft.client.gui.DrawContext;

/** Small, self-contained drawing helpers for the Liquid Glass UI. */
public final class GlassVisuals {
    private GlassVisuals() {}

    public static void panel(DrawContext ctx, int x, int y, int w, int h, int radius,
                             boolean selected, boolean hovered, float phase) {
        if (w <= 2 || h <= 2) return;
        if (GlassPerformance.isEnabled()) {
            rounded(ctx, x, y, w, h, radius, selected ? 0xB84D8199 : 0x88405C70);
            rounded(ctx, x + 1, y + 1, w - 2, h - 2, Math.max(1, radius - 1),
                selected ? 0xE0142A40 : 0xE0101D30);
            return;
        }
        int edge = selected ? 0xA8DDF7FF : hovered ? 0x82D9F3FF : 0x53D0E8FA;
        int surface = selected ? 0xE0142A40 : 0xD9101D30;
        rounded(ctx, x, y, w, h, radius, edge);
        rounded(ctx, x + 1, y + 1, w - 2, h - 2, Math.max(1, radius - 1), surface);

        int reflectionRows = Math.min(18, Math.max(5, h / 3));
        for (int i = 0; i < reflectionRows; i++) {
            int alpha = Math.max(2, 22 - i);
            int color = (alpha << 24) | 0xD9F3FF;
            int inset = Math.min(radius, 5 + i / 3);
            ctx.fill(x + inset, y + 3 + i, x + w - inset, y + 4 + i, color);
        }

        int sweep = x - 76 + (int) (phase * (w + 152));
        for (int row = 8; row < h - 8; row += 3) {
            int sx = sweep + row / 5;
            if (sx < x + w - 3 && sx + 10 > x + 3) {
                int left = Math.max(x + 3, sx);
                int right = Math.min(x + w - 3, sx + 10);
                ctx.fill(left, y + row, right, y + row + 2, 0x13FFFFFF);
            }
        }

        ctx.fill(x + radius, y + 2, x + w - radius, y + 3, 0x55F5FCFF);
        ctx.fill(x + 3, y + h - 3, x + w - 3, y + h - 2, 0x1FFFFFFF);
    }

    public static void rounded(DrawContext ctx, int x, int y, int w, int h,
                               int radius, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        if (r == 0) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        ctx.fill(x + r, y, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.floor(Math.sqrt(Math.max(0.0, r * r - d * d)));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static void switchPill(DrawContext ctx, int x, int y, boolean enabled, float animation) {
        int track = enabled ? 0xE76CD9F6 : 0xA43B4A5D;
        rounded(ctx, x, y, 34, 18, 9, track);
        rounded(ctx, x + (enabled ? 18 : 3), y + 3, 12, 12, 6,
            enabled ? 0xFFF9FEFF : 0xFFDCE7F0);
        if (enabled) {
            ctx.fill(x + 20, y + 4, x + 26, y + 5, 0xAAFFFFFF);
        }
    }
}