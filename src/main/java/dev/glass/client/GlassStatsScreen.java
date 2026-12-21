package dev.glass.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Native in-game statistics center; no browser or external window. */
public final class GlassStatsScreen extends Screen {
    private static final DateTimeFormatter DATE =
        DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm").withZone(ZoneId.systemDefault());
    private List<GlassStats.SessionSummary> sessions;
    private int panelX, panelY, panelW, panelH;
    private float phase;

    public GlassStatsScreen() {
        super(Text.literal("Glass Client — Statistics"));
    }

    @Override
    protected void init() {
        panelW = Math.min(700, width - 32);
        panelH = Math.min(430, height - 28);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        sessions = GlassStats.getRecentSessions();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, width, height, 0xA6030914);
        phase = (System.currentTimeMillis() % 11000L) / 11000.0f;
        GlassVisuals.panel(ctx, panelX, panelY, panelW, panelH, 24, true, false, phase);

        int x = panelX + 24;
        int right = panelX + panelW - 24;
        ctx.drawTextWithShadow(textRenderer, "GLASS CLIENT  /  STATISTICS CENTER",
            x, panelY + 22, 0xFFF0FAFF);
        ctx.drawTextWithShadow(textRenderer, "SESSION OVERVIEW AND LOCAL HISTORY",
            x, panelY + 38, 0xFF87AFC4);

        GlassStats.SessionSummary current = sessions.isEmpty() ? null : sessions.get(0);
        int cardY = panelY + 68;
        int gap = 12;
        int cardW = (right - x - gap * 2) / 3;
        drawMetric(ctx, x, cardY, cardW, "KILLS", Integer.toString(GlassStats.getKills()), 0xFF9CEBFF);
        drawMetric(ctx, x + cardW + gap, cardY, cardW, "DEATHS",
            Integer.toString(GlassStats.getDeaths()), 0xFFFFB8C6);
        drawMetric(ctx, x + (cardW + gap) * 2, cardY, cardW, "PLAYTIME",
            formatDuration(GlassStats.getPlaytimeSeconds()), 0xFFBDEEFF);

        int historyY = cardY + 82;
        ctx.drawTextWithShadow(textRenderer, "RECENT SESSIONS", x, historyY, 0xFFF0FAFF);
        ctx.drawTextWithShadow(textRenderer, "LAST 8 SAVED SESSIONS", right - 148, historyY, 0xFF6F91A5);
        historyY += 22;

        int rowH = 38;
        int maxRows = Math.max(1, (panelY + panelH - 50 - historyY) / rowH);
        int count = Math.min(sessions.size(), maxRows);
        int maxKills = 1;
        for (int i = 0; i < count; i++) maxKills = Math.max(maxKills, sessions.get(i).kills());

        for (int i = 0; i < count; i++) {
            GlassStats.SessionSummary session = sessions.get(i);
            GlassVisuals.panel(ctx, x, historyY + i * rowH, right - x, 32, 9,
                i == 0, false, phase);
            String date = DATE.format(Instant.ofEpochMilli(session.startedAt()));
            ctx.drawTextWithShadow(textRenderer, date, x + 10, historyY + i * rowH + 5, 0xFFDCEBF4);
            ctx.drawTextWithShadow(textRenderer,
                "K " + session.kills() + "   D " + session.deaths() +
                    "   " + formatDuration(session.playtimeSeconds()),
                x + 160, historyY + i * rowH + 5, 0xFF9FC7D9);
            int barX = right - 118;
            int barW = 92;
            int fillW = Math.max(2, (int) (barW * (session.kills() / (double) maxKills)));
            GlassVisuals.rounded(ctx, barX, historyY + i * rowH + 12, barW, 6, 3, 0x654D6B80);
            GlassVisuals.rounded(ctx, barX, historyY + i * rowH + 12, fillW, 6, 3, 0xFF79DDF5);
        }

        ctx.drawTextWithShadow(textRenderer, "F8  CLOSE  •  ESC  CLOSE",
            x, panelY + panelH - 24, 0xFF6F91A5);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawMetric(DrawContext ctx, int x, int y, int w,
                            String label, String value, int accent) {
        GlassVisuals.panel(ctx, x, y, w, 64, 13, true, false, phase);
        ctx.drawTextWithShadow(textRenderer, label, x + 12, y + 10, 0xFF83A7BC);
        ctx.drawTextWithShadow(textRenderer, value, x + 12, y + 31, accent);
    }

    private static String formatDuration(long seconds) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        return String.format(java.util.Locale.ROOT, "%02d:%02d", hours, minutes);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_F8) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
