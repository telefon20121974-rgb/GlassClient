package dev.glass.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class GlassClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Visuals", "Player", "Misc"};
    private static final String[] CATEGORY_HINTS = {
        "Aim and combat tools", "Movement assistance", "World and HUD appearance",
        "Inventory and player", "Extra client utilities"
    };

    private String selected = "Visuals";
    private String search = "";
    private boolean searchFocused;
    private int scroll;
    private int panelX, panelY, panelW, panelH, sidebarW;
    private int contentX, contentRight, listTop, listBottom, cardW, cols;
    private String profileMessage = "DEFAULT PROFILE";
    private float phase;

    public GlassClickGui() {
        super(Text.literal("Glass Client — Liquid Glass"));
    }

    @Override
    protected void init() {
        panelW = Math.max(320, Math.min(900, width - 28));
        panelH = Math.max(270, Math.min(560, height - 24));
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        sidebarW = Math.min(174, Math.max(126, panelW / 4));
        contentX = panelX + sidebarW + 22;
        contentRight = panelX + panelW - 20;
        listTop = panelY + 112;
        listBottom = panelY + panelH - 54;
        int contentW = Math.max(120, contentRight - contentX);
        cols = contentW >= 520 ? 2 : 1;
        cardW = Math.max(105, (contentW - (cols - 1) * 12) / cols);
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
        ctx.drawTextWithShadow(textRenderer, "v0.3  /  1.21.8", x, y + 63, 0xFF6D91A7);
    }

    private void drawCategories(DrawContext ctx, int mouseX, int mouseY) {
        int y = panelY + 112;
        for (int i = 0; i < CATEGORIES.length; i++) {
            String category = CATEGORIES[i];
            boolean active = selected.equals(category);
            int x = panelX + 12;
            int w = sidebarW - 24;
            boolean hovered = inside(mouseX, mouseY, x, y, w, 38);
            if (active || hovered) GlassVisuals.panel(ctx, x, y, w, 38, 12, active, hovered, phase);
            ctx.drawTextWithShadow(textRenderer, String.format(Locale.ROOT, "%02d", i + 1),
                x + 10, y + 7, active ? 0xFFBDEFFF : 0xFF6E8DA1);
            ctx.drawTextWithShadow(textRenderer, category, x + 37, y + 7,
                active ? 0xFFF6FCFF : 0xFFB5C9D7);
            if (active) GlassVisuals.rounded(ctx, x + w - 9, y + 14, 4, 10, 2, 0xFF83E6FF);
            y += 46;
        }
        int bottomY = panelY + panelH - 68;
        GlassVisuals.rounded(ctx, panelX + 17, bottomY, sidebarW - 34, 1, 1, 0x397DAFC5);
        ctx.drawTextWithShadow(textRenderer, "RIGHT SHIFT", panelX + 22, bottomY + 12, 0xFFB9D5E3);
        ctx.drawTextWithShadow(textRenderer, "OPEN / CLOSE", panelX + 22, bottomY + 25, 0xFF6F91A5);
    }

    private void drawContent(DrawContext ctx, int mouseX, int mouseY) {
        int headY = panelY + 24;
        ctx.drawTextWithShadow(textRenderer, selected.toUpperCase(Locale.ROOT) + " MODULES",
            contentX, headY, 0xFFF0FAFF);
        ctx.drawTextWithShadow(textRenderer, categoryHint(selected),
            contentX, headY + 15, 0xFF87AFC4);

        int enabled = (int) GlassClient.MODULES.values().stream().filter(Boolean::booleanValue).count();
        int chipW = 92;
        int chipX = contentRight - chipW;
        GlassVisuals.panel(ctx, chipX, headY - 5, chipW, 28, 12, true,
            inside(mouseX, mouseY, chipX, headY - 5, chipW, 28), phase);
        ctx.drawTextWithShadow(textRenderer, "●  " + enabled + " ACTIVE",
            chipX + 10, headY + 4, 0xFFBDEEFF);

        int searchY = panelY + 66;
        GlassVisuals.panel(ctx, contentX, searchY, Math.max(110, contentRight - contentX), 30,
            10, searchFocused, inside(mouseX, mouseY, contentX, searchY,
                Math.max(110, contentRight - contentX), 30), phase);
        String shown = search.isEmpty() ? "Search modules..." : search;
        ctx.drawTextWithShadow(textRenderer, (searchFocused ? "› " : "⌕ ") + shown,
            contentX + 10, searchY + 10, search.isEmpty() ? 0xFF6F91A5 : 0xFFEAF7FF);
        if (searchFocused) ctx.fill(contentX + 12 + textRenderer.getWidth(shown),
            searchY + 8, contentX + 13 + textRenderer.getWidth(shown), searchY + 22, 0xFFBDEEFF);

        List<String> modules = filteredModules();
        int rows = (modules.size() + cols - 1) / cols;
        int cardH = 70;
        int gapY = 10;
        int maxScroll = Math.max(0, rows * (cardH + gapY) - (listBottom - listTop));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        ctx.enableScissor(contentX, listTop, contentRight, listBottom);
        for (int i = 0; i < modules.size(); i++) {
            String name = modules.get(i);
            int col = i % cols;
            int row = i / cols;
            int x = contentX + col * (cardW + 12);
            int y = listTop + row * (cardH + gapY) - scroll;
            boolean active = GlassClient.enabled(name);
            boolean hovered = inside(mouseX, mouseY, x, y, cardW, cardH);
            GlassVisuals.panel(ctx, x, y, cardW, cardH, 14, active, hovered, phase);
            GlassVisuals.rounded(ctx, x + 12, y + 13, 4, 4, 2,
                active ? 0xFF80E7FF : 0xFF536B7D);
            ctx.drawTextWithShadow(textRenderer, name, x + 22, y + 10,
                active ? 0xFFF6FCFF : 0xFFD3E1EA);
            ctx.drawTextWithShadow(textRenderer, descriptionFor(name), x + 12, y + 31, 0xFF87A5B8);
            GlassVisuals.switchPill(ctx, x + cardW - 46, y + 47, active, phase);
            ctx.drawTextWithShadow(textRenderer, active ? "ON" : "OFF",
                x + 12, y + 49, active ? 0xFF91E5F8 : 0xFF758A9B);
        }
        ctx.disableScissor();

        if (modules.isEmpty()) {
            ctx.drawTextWithShadow(textRenderer, "No matching modules",
                contentX + 12, listTop + 12, 0xFF9BB5C5);
        } else if (maxScroll > 0) {
            ctx.drawTextWithShadow(textRenderer, "SCROLL TO EXPLORE",
                contentRight - 104, listBottom + 5, 0xFF6F91A5);
        }
    }

    private void drawFooter(DrawContext ctx) {
        int y = panelY + panelH - 34;
        int x = contentX;
        ctx.fill(x, y - 8, contentRight, y - 7, 0x287DC3D8);
        ctx.drawTextWithShadow(textRenderer, profileMessage, x, y, 0xFF6F91A5);
        if (contentRight - x >= 360) {
            int[] offsets = {-260, -194, -128, -62};
            String[] labels = {"SAVE", "LOAD", "EXPORT", "IMPORT"};
            for (int i = 0; i < offsets.length; i++) {
                int bx = contentRight + offsets[i];
                GlassVisuals.panel(ctx, bx, y - 5, 58, 22, 8, false, false, phase);
                ctx.drawTextWithShadow(textRenderer, labels[i], bx + 8, y + 2, 0xFFBDEEFF);
            }
        }
    }

    private List<String> filteredModules() {
        List<String> result = new ArrayList<>();
        String query = search.toLowerCase(Locale.ROOT).trim();
        for (String name : GlassClient.MODULES.keySet()) {
            boolean inCategory = switch (selected) {
                case "Combat" -> List.of("Attack Aura", "Velocity", "Target HUD").contains(name);
                case "Movement" -> List.of("Auto Sprint").contains(name);
                case "Visuals" -> List.of("HUD", "ESP", "X-Ray", "FullBright", "Coordinates", "FPS", "Ping", "Armor HUD", "System HUD", "Session Stats").contains(name);
                case "Player" -> List.of("Auto Totem", "Auto Eat").contains(name);
                case "Misc" -> List.of("Keybinds", "Staff Alert", "Script Engine", "Performance Mode").contains(name);
                default -> false;
            };
            if (inCategory && (query.isEmpty() || name.toLowerCase(Locale.ROOT).contains(query)
                || descriptionFor(name).toLowerCase(Locale.ROOT).contains(query))) result.add(name);
        }
        return result;
    }

    private String categoryHint(String category) {
        for (int i = 0; i < CATEGORIES.length; i++)
            if (CATEGORIES[i].equals(category)) return CATEGORY_HINTS[i];
        return "Client modules";
    }

    private String descriptionFor(String name) {
        return switch (name) {
            case "HUD" -> "Clean on-screen information";
            case "ESP" -> "Highlight other players";
            case "X-Ray" -> "Brighten dark environments";
            case "FullBright" -> "Maximum world brightness";
            case "Auto Sprint" -> "Sprint while moving forward";
            case "Auto Totem" -> "Move a totem to offhand";
            case "Auto Eat" -> "Eat hotbar food when hunger is low";
            case "Velocity" -> "Reduce incoming knockback";
            case "Coordinates" -> "Show live world coordinates";
            case "FPS" -> "Display current frame rate";
            case "Ping" -> "Display server latency";
            case "Armor HUD" -> "Show equipped armor items";
            case "System HUD" -> "Show CPU and memory usage";
            case "Session Stats" -> "Show saved session kills and deaths";
            case "Attack Aura" -> "Automatic nearby-target attack";
            case "Target HUD" -> "Show current target status";
            case "Keybinds" -> "Show client hotkeys";
            case "Staff Alert" -> "Heuristic staff-name alert";
            case "Script Engine" -> "Run local JavaScript add-ons";
            case "Performance Mode" -> "Reduce render distance and client workload";
            default -> "Client module";
        };
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int searchY = panelY + 66;
        searchFocused = inside(mouseX, mouseY, contentX, searchY,
            Math.max(110, contentRight - contentX), 30);
        if (searchFocused) return true;

        int footerY = panelY + panelH - 34;
        if (contentRight - contentX >= 360 && mouseY >= footerY - 5 && mouseY < footerY + 17) {
            if (inside(mouseX, mouseY, contentRight - 260, footerY - 5, 58, 22)) {
                profileMessage = GlassConfig.saveProfile("default") ? "SAVED" : "SAVE FAILED";
                return true;
            }
            if (inside(mouseX, mouseY, contentRight - 194, footerY - 5, 58, 22)) {
                profileMessage = GlassConfig.loadProfile("default") ? "LOADED" : "NO PROFILE";
                return true;
            }
            if (inside(mouseX, mouseY, contentRight - 128, footerY - 5, 58, 22)) {
                profileMessage = GlassConfig.exportProfiles() ? "EXPORTED" : "EXPORT FAILED";
                return true;
            }
            if (inside(mouseX, mouseY, contentRight - 62, footerY - 5, 58, 22)) {
                profileMessage = GlassConfig.importProfiles() ? "IMPORTED" : "NO BACKUP";
                return true;
            }
        }

        int y = panelY + 112;
        for (String category : CATEGORIES) {
            if (inside(mouseX, mouseY, panelX + 12, y, sidebarW - 24, 38)) {
                selected = category;
                scroll = 0;
                searchFocused = false;
                return true;
            }
            y += 46;
        }

        if (inside(mouseX, mouseY, contentX, listTop, contentRight - contentX, listBottom - listTop)) {
            List<String> modules = filteredModules();
            int cardH = 70;
            int gapY = 10;
            for (int i = 0; i < modules.size(); i++) {
                int col = i % cols;
                int row = i / cols;
                int x = contentX + col * (cardW + 12);
                int cy = listTop + row * (cardH + gapY) - scroll;
                if (inside(mouseX, mouseY, x, cy, cardW, cardH)) {
                    GlassClient.toggle(modules.get(i));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (inside(mouseX, mouseY, contentX, listTop, contentRight - contentX, listBottom - listTop)) {
            scroll -= (int) (verticalAmount * 28);
            int rows = (filteredModules().size() + cols - 1) / cols;
            int max = Math.max(0, rows * 80 - (listBottom - listTop));
            scroll = Math.max(0, Math.min(scroll, max));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && !Character.isISOControl(chr) && search.length() < 32) {
            search += chr;
            scroll = 0;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (searchFocused) {
                searchFocused = false;
                return true;
            }
            close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        if (searchFocused && keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        if (searchFocused && keyCode == GLFW.GLFW_KEY_ENTER) {
            searchFocused = false;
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
