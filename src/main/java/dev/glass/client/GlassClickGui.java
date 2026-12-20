package dev.glass.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class GlassClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Visuals", "Player", "Misc"};
    private static final String[] CATEGORY_HINTS = {
        "Aim and combat tools", "Movement assistance", "World and HUD appearance",
        "Inventory and player", "Extra client utilities"
    };

    private String selected = "Visuals";
    private int panelX, panelY, panelW, panelH;
    private int sidebarW;
    private float phase;

    public GlassClickGui() {
        super(Text.literal("Glass Client — Liquid Glass"));
    }

    @Override
    protected void init() {
        panelW = Math.max(320, Math.min(860, width - 28));
        panelH = Math.max(270, Math.min(520, height - 24));
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        sidebarW = Math.min(174, Math.max(126, panelW / 4));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, width, height, 0x8F030916);
        phase = (System.currentTimeMillis() % 11000L) / 11000.0f;

        GlassVisuals.panel(ctx, panelX, panelY, panelW, panelH, 26, true, false, phase);
        GlassVisuals.rounded(ctx, panelX + 2, panelY + 2, sidebarW, panelH - 4, 23, 0xAA0A1728);
        ctx.fill(panelX + sidebarW, panelY + 22, panelX + sidebarW + 1, panelY + panelH - 22,
            0x45D7F3FF);

        drawBrand(ctx);
        drawCategories(ctx, mouseX, mouseY);
        drawContent(ctx, mouseX, mouseY);
        drawFooter(ctx);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawBrand(DrawContext ctx) {
        int x = panelX + 22;
        int y = panelY + 20;
        GlassVisuals.rounded(ctx, x, y, 34, 34, 12, 0xB34D9DBB);
        GlassVisuals.rounded(ctx, x + 1, y + 1, 32, 32, 11, 0xA81C4058);
        ctx.drawTextWithShadow(textRenderer, "G", x + 12, y + 9, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "GLASS", x + 44, y + 1, 0xFFF0FAFF);
        ctx.drawTextWithShadow(textRenderer, "LIQUID EDITION", x + 44, y + 15, 0xFF86B5CA);
        ctx.drawTextWithShadow(textRenderer, "CLIENT INTERFACE", x, y + 50, 0xFF6D91A7);
        ctx.drawTextWithShadow(textRenderer, "v0.2  /  1.21.8", x, y + 63, 0xFF6D91A7);
    }

    private void drawCategories(DrawContext ctx, int mouseX, int mouseY) {
        int y = panelY + 112;
        for (int i = 0; i < CATEGORIES.length; i++) {
            String category = CATEGORIES[i];
            boolean active = selected.equals(category);
            int x = panelX + 12;
            int w = sidebarW - 24;
            int h = 38;
            boolean hovered = inside(mouseX, mouseY, x, y, w, h);
            if (active || hovered) {
                GlassVisuals.panel(ctx, x, y, w, h, 12, active, hovered, phase);
            }
            ctx.drawTextWithShadow(textRenderer, String.format("%02d", i + 1),
                x + 10, y + 7, active ? 0xFFBDEFFF : 0xFF6E8DA1);
            ctx.drawTextWithShadow(textRenderer, category, x + 37, y + 7,
                active ? 0xFFF6FCFF : 0xFFB5C9D7);
            if (active) {
                GlassVisuals.rounded(ctx, x + w - 9, y + 14, 4, 10, 2, 0xFF83E6FF);
            }
            y += 46;
        }

        int bottomY = panelY + panelH - 68;
        GlassVisuals.rounded(ctx, panelX + 17, bottomY, sidebarW - 34, 1, 1, 0x397DAFC5);
        ctx.drawTextWithShadow(textRenderer, "RIGHT SHIFT", panelX + 22, bottomY + 12, 0xFFB9D5E3);
        ctx.drawTextWithShadow(textRenderer, "OPEN / CLOSE", panelX + 22, bottomY + 25, 0xFF6F91A5);
    }

    private void drawContent(DrawContext ctx, int mouseX, int mouseY) {
        int contentX = panelX + sidebarW + 22;
        int contentRight = panelX + panelW - 20;
        int contentW = Math.max(120, contentRight - contentX);
        int headY = panelY + 24;

        ctx.drawTextWithShadow(textRenderer, selected.toUpperCase() + " MODULES",
            contentX, headY, 0xFFF0FAFF);
        ctx.drawTextWithShadow(textRenderer, categoryHint(selected),
            contentX, headY + 15, 0xFF87AFC4);

        int enabled = 0;
        for (boolean state : GlassClient.MODULES.values()) if (state) enabled++;
        int chipW = 92;
        int chipX = contentRight - chipW;
        GlassVisuals.panel(ctx, chipX, headY - 5, chipW, 28, 12, true,
            inside(mouseX, mouseY, chipX, headY - 5, chipW, 28), phase);
        ctx.drawTextWithShadow(textRenderer, "●  " + enabled + " ACTIVE",
            chipX + 10, headY + 4, 0xFFBDEEFF);

        List<String> modules = modulesFor(selected);
        int startY = panelY + 98;
        int cols = contentW >= 520 ? 2 : 1;
        int gapX = 12;
        int cardW = Math.max(105, (contentW - (cols - 1) * gapX) / cols);
        int cardH = 78;
        int gapY = 12;

        for (int i = 0; i < modules.size(); i++) {
            String name = modules.get(i);
            int col = i % cols;
            int row = i / cols;
            int x = contentX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);
            boolean active = GlassClient.enabled(name);
            boolean hovered = inside(mouseX, mouseY, x, y, cardW, cardH);
            GlassVisuals.panel(ctx, x, y, cardW, cardH, 15, active, hovered, phase);

            GlassVisuals.rounded(ctx, x + 13, y + 14, 4, 4, 2,
                active ? 0xFF80E7FF : 0xFF536B7D);
            ctx.drawTextWithShadow(textRenderer, name, x + 24, y + 11,
                active ? 0xFFF6FCFF : 0xFFD3E1EA);
            ctx.drawTextWithShadow(textRenderer, descriptionFor(name), x + 13, y + 34,
                0xFF87A5B8);

            int switchX = x + cardW - 48;
            GlassVisuals.switchPill(ctx, switchX, y + 53, active, phase);
            ctx.drawTextWithShadow(textRenderer, active ? "ENABLED" : "DISABLED",
                x + 13, y + 56, active ? 0xFF91E5F8 : 0xFF758A9B);
        }

        if (modules.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "No modules in this category",
                contentX + 12, startY + 12, 0xFF9BB5C5);
        }
    }

    private void drawFooter(DrawContext ctx) {
        int y = panelY + panelH - 34;
        int x = panelX + sidebarW + 22;
        ctx.fill(x, y - 8, panelX + panelW - 20, y - 7, 0x287DC3D8);
        ctx.drawTextWithShadow(textRenderer, "GLASS SURFACE  •  SOFT REFLECTIONS  •  LIVE CONTROLS",
            x, y, 0xFF6F91A5);
        ctx.drawTextWithShadow(textRenderer, "ESC", panelX + panelW - 48, y, 0xFFB5D9E8);
    }

    private String categoryHint(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(category)) return CATEGORY_HINTS[i];
        }
        return "Client modules";
    }

    private List<String> modulesFor(String category) {
        List<String> result = new ArrayList<>();
        for (String name : GlassClient.MODULES.keySet()) {
            boolean include = switch (category) {
                case "Combat" -> List.of("Attack Aura", "Velocity", "Target HUD").contains(name);
                case "Movement" -> List.of("Auto Sprint", "No Slow").contains(name);
                case "Visuals" -> List.of("HUD", "ESP", "X-Ray", "FullBright", "Coordinates", "FPS", "Ping", "Armor HUD").contains(name);
                case "Player" -> List.of("Auto Totem").contains(name);
                default -> List.of("Keybinds", "Staff Alert").contains(name);
            };
            if (include) result.add(name);
        }
        return result;
    }

    private String descriptionFor(String name) {
        return switch (name) {
            case "HUD" -> "Clean on-screen information";
            case "ESP" -> "Highlight other players";
            case "X-Ray" -> "Brighten dark environments";
            case "FullBright" -> "Maximum world brightness";
            case "Auto Sprint" -> "Sprint while moving forward";
            case "Auto Totem" -> "Move a totem to offhand";
            case "Velocity" -> "Reduce incoming knockback";
            case "Coordinates" -> "Show live world coordinates";
            case "FPS" -> "Display current frame rate";
            case "Ping" -> "Display server latency";
            case "Armor HUD" -> "Show equipped armor items";
            case "Attack Aura" -> "Automatic nearby-target attack";
            case "Target HUD" -> "Show current target status";
            
            case "Keybinds" -> "Show client hotkeys";
            case "Staff Alert" -> "Heuristic staff-name alert";
            default -> "Client module";
        };
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int y = panelY + 112;
        for (String category : CATEGORIES) {
            int x = panelX + 12;
            int w = sidebarW - 24;
            if (inside(mouseX, mouseY, x, y, w, 38)) {
                selected = category;
                return true;
            }
            y += 46;
        }

        int contentX = panelX + sidebarW + 22;
        int contentW = Math.max(120, panelX + panelW - 20 - contentX);
        int cols = contentW >= 520 ? 2 : 1;
        int gapX = 12;
        int cardW = Math.max(105, (contentW - (cols - 1) * gapX) / cols);
        int cardH = 78;
        int gapY = 12;
        int startY = panelY + 98;
        List<String> modules = modulesFor(selected);
        for (int i = 0; i < modules.size(); i++) {
            int col = i % cols;
            int row = i / cols;
            int x = contentX + col * (cardW + gapX);
            int cy = startY + row * (cardH + gapY);
            if (inside(mouseX, mouseY, x, cy, cardW, cardH)) {
                GlassClient.toggle(modules.get(i));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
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