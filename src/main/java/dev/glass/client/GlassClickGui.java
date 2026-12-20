package dev.glass.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class GlassClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "Render", "Player", "Misc"};
    private String selected = "Combat";
    private int panelX, panelY, panelW, panelH;

    public GlassClickGui() { super(Text.literal("Glass Client")); }

    @Override
    protected void init() {
        panelW = Math.min(560, width - 32);
        panelH = Math.min(350, height - 32);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, width, height, 0x55060D18);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE8172636);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 2, 0xFF78DFFF);
        ctx.fill(panelX, panelY, panelX + 145, panelY + panelH, 0xAA0D1928);
        ctx.fill(panelX + 144, panelY + 1, panelX + 145, panelY + panelH - 1, 0x6678DFFF);
        ctx.drawTextWithShadow(textRenderer, "GLASS", panelX + 18, panelY + 16, 0xFFBDEEFF);
        ctx.drawTextWithShadow(textRenderer, "CLIENT  /  1.21.8", panelX + 18, panelY + 30, 0xFF7899AD);

        int cy = panelY + 58;
        for (String category : CATEGORIES) {
            boolean active = selected.equals(category);
            ctx.fill(panelX + 9, cy - 4, panelX + 136, cy + 16, active ? 0xAA39728D : 0x00000000);
            ctx.drawTextWithShadow(textRenderer, (active ? "› " : "  ") + category,
                panelX + 20, cy, active ? 0xFFBDEEFF : 0xFFB0C5D3);
            cy += 27;
        }
        ctx.drawTextWithShadow(textRenderer, selected.toUpperCase() + " MODULES",
            panelX + 166, panelY + 17, 0xFFBDEEFF);
        ctx.drawTextWithShadow(textRenderer, "Click a module to toggle it",
            panelX + 166, panelY + 31, 0xFF7899AD);

        List<String> visible = modulesFor(selected);
        int startY = panelY + 62;
        for (int i = 0; i < visible.size(); i++) {
            String name = visible.get(i);
            int col = i / 6, row = i % 6;
            int x = panelX + 164 + col * 180, y = startY + row * 42;
            boolean on = GlassClient.enabled(name);
            ctx.fill(x, y, x + 166, y + 33, on ? 0xAA28566B : 0x88404D5D);
            ctx.fill(x, y, x + 166, y + 1, on ? 0xFF78DFFF : 0x667C91A0);
            ctx.drawTextWithShadow(textRenderer, name, x + 9, y + 7, 0xFFF0FAFF);
            ctx.drawTextWithShadow(textRenderer, on ? "ON" : "OFF", x + 132, y + 7,
                on ? 0xFF83E6FF : 0xFF8A9AA8);
        }
        ctx.drawTextWithShadow(textRenderer, "RIGHT SHIFT  •  CLOSE",
            panelX + panelW - 156, panelY + panelH - 18, 0xFF7899AD);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private List<String> modulesFor(String category) {
        List<String> result = new ArrayList<>();
        for (String name : GlassClient.MODULES.keySet()) {
            boolean include = switch (category) {
                case "Combat" -> List.of("Attack Aura", "Velocity", "Auto Potion", "Target HUD").contains(name);
                case "Movement" -> List.of("Auto Sprint", "No Slow").contains(name);
                case "Render" -> List.of("HUD", "ESP", "X-Ray", "FullBright").contains(name);
                case "Player" -> List.of("Auto Totem").contains(name);
                default -> List.of("Keybinds", "Staff Alert").contains(name);
            };
            if (include) result.add(name);
        }
        return result;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int cy = panelY + 54;
        for (String category : CATEGORIES) {
            if (mouseX >= panelX + 8 && mouseX <= panelX + 140 &&
                mouseY >= cy - 4 && mouseY <= cy + 18) {
                selected = category;
                return true;
            }
            cy += 27;
        }
        List<String> visible = modulesFor(selected);
        int startY = panelY + 62;
        for (int i = 0; i < visible.size(); i++) {
            int col = i / 6, row = i % 6;
            int x = panelX + 164 + col * 180, y = startY + row * 42;
            if (mouseX >= x && mouseX <= x + 166 && mouseY >= y && mouseY <= y + 33) {
                GlassClient.toggle(visible.get(i));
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
    public void close() { if (client != null) client.setScreen(null); }
    @Override
    public boolean shouldPause() { return false; }
}