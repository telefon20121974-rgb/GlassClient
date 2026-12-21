package dev.glass.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GlassClient implements ClientModInitializer {
    public static final String MOD_ID = "glassclient";
    public static final Map<String, Boolean> MODULES = new LinkedHashMap<>();
    public static LivingEntity currentTarget;
    public static KeyBinding clickGuiKey;
    public static KeyBinding toggleHudKey;
    public static KeyBinding statsKey;
    public static KeyBinding performanceKey;
    private static double oldGamma = 1.0;
    private static boolean gammaSaved = false;
    private static int staffAlertCooldown = 0;
    private static boolean autoEatActive = false;
    private static boolean previousUsePressed = false;
    private static int previousSelectedSlot = -1;
    private static int autoEatSelectedSlot = -1;
    private static boolean scriptEngineWasEnabled = false;
    private static int entityRefreshTicks;
    private static int auraRefreshTicks;
    private static int staffCheckTicks;
    private static int totemCheckTicks;
    private static int autoEatSearchCooldown;
    private static int espRefreshTicks;
    private static boolean espWasEnabled;
    private static final List<Entity> entitySnapshot = new ArrayList<>();

    static {
        for (String name : new String[] {
            "HUD", "ESP", "X-Ray", "Auto Sprint", "FullBright", "Auto Totem",
            "Velocity", "Attack Aura", "Target HUD", "Keybinds", "Staff Alert",
            "Coordinates", "FPS", "Ping", "Armor HUD", "Script Engine", "Auto Eat", "System HUD", "Session Stats", "Performance Mode"
        }) MODULES.put(name, false);
        MODULES.put("HUD", true);
        MODULES.put("Keybinds", true);
    }

    @Override
    public void onInitializeClient() {
        GlassConfig.load();
        GlassStats.initialize();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> GlassStats.close());
        clickGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.glassclient.clickgui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
            KeyBinding.MISC_CATEGORY
        ));
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.glassclient.hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H,
            KeyBinding.MISC_CATEGORY
        ));
        statsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.glassclient.stats", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8,
            KeyBinding.MISC_CATEGORY
        ));
        performanceKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.glassclient.performance", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7,
            KeyBinding.MISC_CATEGORY
        ));

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "glass_hud"), (context, tickCounter) -> {
            if (!enabled("HUD")) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null) return;
            int x = 8, y = 8;
            GlassVisuals.panel(context, x - 4, y - 4, 154, 53, 12, true, false,
                (System.currentTimeMillis() % 11000L) / 11000.0f);
            context.drawTextWithShadow(mc.textRenderer, "GLASS CLIENT", x, y, 0xFFBDEEFF);
            context.drawTextWithShadow(mc.textRenderer,
                "FPS " + mc.getCurrentFps() + "  XYZ " +
                (int)mc.player.getX() + " " + (int)mc.player.getY() + " " + (int)mc.player.getZ(),
                x, y + 13, 0xFFEAF7FF);
            context.drawTextWithShadow(mc.textRenderer,
                "Modules " + MODULES.values().stream().filter(Boolean::booleanValue).count(),
                x, y + 26, 0xFF9FC7D9);
            int infoY = y + 40;
            if (enabled("Coordinates")) {
                var pos = mc.player.getBlockPos();
                context.drawTextWithShadow(mc.textRenderer,
                    "XYZ " + pos.getX() + " / " + pos.getY() + " / " + pos.getZ(),
                    x, infoY, 0xFFEAF7FF);
                infoY += 12;
            }
            if (enabled("FPS")) {
                context.drawTextWithShadow(mc.textRenderer, "FPS " + mc.getCurrentFps(),
                    x, infoY, 0xFFBDEEFF);
                infoY += 12;
            }
            if (enabled("Ping") && mc.getNetworkHandler() != null) {
                var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (entry != null) {
                    context.drawTextWithShadow(mc.textRenderer, "PING " + entry.getLatency() + " ms",
                        x, infoY, 0xFFBDEEFF);
                    infoY += 12;
                }
            }
            if (enabled("System HUD") && GlassSystemMonitor.isAvailable()) {
                context.drawTextWithShadow(mc.textRenderer, GlassSystemMonitor.getHudText(),
                    x, infoY, 0xFFBDEEFF);
                infoY += 12;
            }
            if (enabled("Session Stats")) {
                context.drawTextWithShadow(mc.textRenderer,
                    "SESSION K " + GlassStats.getKills() + "  D " + GlassStats.getDeaths() +
                    "  " + formatDuration(GlassStats.getPlaytimeSeconds()),
                    x, infoY, 0xFFBDEEFF);
                infoY += 12;
            }
            if (enabled("Armor HUD")) {
                int ax = mc.getWindow().getScaledWidth() / 2 - 72;
                int ay = mc.getWindow().getScaledHeight() - 42;
                net.minecraft.entity.EquipmentSlot[] armorSlots = {
                    net.minecraft.entity.EquipmentSlot.HEAD,
                    net.minecraft.entity.EquipmentSlot.CHEST,
                    net.minecraft.entity.EquipmentSlot.LEGS,
                    net.minecraft.entity.EquipmentSlot.FEET
                };
                for (net.minecraft.entity.EquipmentSlot armorSlot : armorSlots) {
                    ItemStack armor = mc.player.getEquippedStack(armorSlot);
                    if (!armor.isEmpty()) context.drawItem(armor, ax, ay);
                    ax += 18;
                }
            }
            if (enabled("Target HUD") && currentTarget != null && currentTarget.isAlive()) {
                int tx = mc.getWindow().getScaledWidth() / 2 + 12;
                int ty = mc.getWindow().getScaledHeight() / 2 + 12;
                GlassVisuals.panel(context, tx, ty, 132, 34, 10, true, false,
                    (System.currentTimeMillis() % 11000L) / 11000.0f);
                context.drawTextWithShadow(mc.textRenderer, currentTarget.getName().getString(),
                    tx + 6, ty + 6, 0xFFFFFFFF);
                context.drawTextWithShadow(mc.textRenderer,
                    String.format(java.util.Locale.ROOT, "%.1f HP", currentTarget.getHealth()),
                    tx + 6, ty + 19, 0xFFBDEEFF);
            }
            if (enabled("Keybinds")) {
                int ky = 62;
                GlassVisuals.panel(context, 6, ky - 4, 98, 22, 8, false, false,
                    (System.currentTimeMillis() % 11000L) / 11000.0f);
                context.drawTextWithShadow(mc.textRenderer, "RIGHT SHIFT  GUI", 10, ky, 0xFFBDEEFF);
                context.drawTextWithShadow(mc.textRenderer, "H  HUD", 10, ky + 10, 0xFFEAF7FF);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(MinecraftClient mc) {
        while (clickGuiKey.wasPressed()) mc.setScreen(new GlassClickGui());
        while (toggleHudKey.wasPressed()) toggle("HUD");
        while (statsKey.wasPressed()) mc.setScreen(new GlassStatsScreen());
        while (performanceKey.wasPressed()) toggle("Performance Mode");
        if (enabled("Performance Mode") != GlassPerformance.isEnabled()) {
            GlassPerformance.setEnabled(enabled("Performance Mode"));
        }
        GlassPerformance.tick(mc);
        if (mc.player == null || mc.world == null) {
            stopAutoEat(mc);
            currentTarget = null;
            return;
        }
        if (enabled("Auto Sprint")) mc.player.setSprinting(mc.player.forwardSpeed > 0.0F);
        updateBrightness(mc);
        if (++entityRefreshTicks >= (GlassPerformance.isEnabled() ? 6 : 3)) {
            entityRefreshTicks = 0;
            entitySnapshot.clear();
            for (Entity entity : mc.world.getEntities()) entitySnapshot.add(entity);
        }
        boolean espEnabled = enabled("ESP");
        if (espEnabled != espWasEnabled ||
            (espEnabled && ++espRefreshTicks >= (GlassPerformance.isEnabled() ? 8 : 4))) {
            espRefreshTicks = 0;
            updateEsp(mc, entitySnapshot);
            espWasEnabled = espEnabled;
        }
        if (enabled("Attack Aura")) {
            if (++auraRefreshTicks >= (GlassPerformance.isEnabled() ? 3 : 1)) {
                auraRefreshTicks = 0;
                updateAura(mc, entitySnapshot);
            }
        } else {
            currentTarget = null;
        }
        if (++totemCheckTicks >= 10) { totemCheckTicks = 0; updateTotem(mc); }
        updateAutoEat(mc);
        updateVelocity(mc);
        updatePotion(mc);
        if (++staffCheckTicks >= 20) {
            staffCheckTicks = 0;
            updateStaffAlerts(mc);
        }
        GlassStats.tick(mc);
        if (enabled("System HUD")) {
            if (!GlassSystemMonitor.isInitialized()) GlassSystemMonitor.initialize();
            GlassSystemMonitor.tick();
        }
        boolean scriptsEnabled = enabled("Script Engine");
        if (scriptsEnabled && !scriptEngineWasEnabled) ScriptManager.loadAll();
        else if (!scriptsEnabled && scriptEngineWasEnabled) ScriptManager.unloadAll();
        scriptEngineWasEnabled = scriptsEnabled;
        if (scriptsEnabled) ScriptManager.tick();
    }

    private static void updateBrightness(MinecraftClient mc) {
        boolean bright = enabled("FullBright") || enabled("X-Ray");
        if (bright && !gammaSaved) {
            oldGamma = mc.options.getGamma().getValue();
            gammaSaved = true;
        }
        if (bright && mc.options.getGamma().getValue() != 16.0) mc.options.getGamma().setValue(16.0);
        else if (!bright && gammaSaved) {
            mc.options.getGamma().setValue(oldGamma);
            gammaSaved = false;
        }
    }

    private static void updateEsp(MinecraftClient mc, List<Entity> entities) {
        for (Entity entity : entities) {
            if (entity instanceof PlayerEntity player && player != mc.player &&
                entity.isGlowing() != enabled("ESP")) {
                entity.setGlowing(enabled("ESP"));
            }
        }
    }

    private static void updateTotem(MinecraftClient mc) {
        if (!enabled("Auto Totem") || mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isOf(Items.TOTEM_OF_UNDYING)) {
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,
                    inventoryIndexToSlot(i), 40, SlotActionType.SWAP, mc.player);
                break;
            }
        }
    }

    private static int inventoryIndexToSlot(int index) {
        if (index >= 0 && index < 9) return 36 + index;
        return index;
    }

    private static void updateAura(MinecraftClient mc, List<Entity> entities) {
        if (!enabled("Attack Aura")) {
            currentTarget = null;
            return;
        }
        LivingEntity best = null;
        double bestDistance = 4.2;
        for (Entity entity : entities) {
            if (!(entity instanceof LivingEntity living) || entity == mc.player ||
                !living.isAlive() || living.isRemoved()) continue;
            if (living instanceof PlayerEntity p && (p.isSpectator() || p.isCreative())) continue;
            double distance = mc.player.distanceTo(living);
            if (distance < bestDistance && mc.player.canSee(living)) {
                best = living;
                bestDistance = distance;
            }
        }
        currentTarget = best;
        if (best != null && mc.player.getAttackCooldownProgress(0.0F) >= 0.92F) {
            mc.interactionManager.attackEntity(mc.player, best);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }

    private static void updateVelocity(MinecraftClient mc) {
        if (enabled("Velocity") && mc.player.hurtTime > 0) {
            var v = mc.player.getVelocity();
            mc.player.setVelocity(v.multiply(0.35, 1.0, 0.35));
        }
    }


    private static void updateAutoEat(MinecraftClient mc) {
        if (!enabled("Auto Eat") || mc.player == null) {
            stopAutoEat(mc);
            return;
        }
        if (mc.player.getHungerManager().getFoodLevel() > 16) {
            stopAutoEat(mc);
            return;
        }
        if (!autoEatActive) {
            if (autoEatSearchCooldown > 0) {
                autoEatSearchCooldown--;
                return;
            }
            if (mc.player.isUsingItem()) return;
            int foodSlot = -1;
            for (int slot = 0; slot < 9; slot++) {
                if (mc.player.getInventory().getStack(slot).get(DataComponentTypes.FOOD) != null) {
                    foodSlot = slot;
                    break;
                }
            }
            if (foodSlot < 0) {
                autoEatSearchCooldown = 10;
                return;
            }
            previousSelectedSlot = mc.player.getInventory().getSelectedSlot();
            previousUsePressed = mc.options.useKey.isPressed();
            autoEatSelectedSlot = foodSlot;
            mc.player.getInventory().setSelectedSlot(foodSlot);
            autoEatActive = true;
        }
        mc.options.useKey.setPressed(true);
    }

    private static void stopAutoEat(MinecraftClient mc) {
        if (!autoEatActive) return;
        mc.options.useKey.setPressed(previousUsePressed);
        if (mc.player != null && previousSelectedSlot >= 0 &&
            mc.player.getInventory().getSelectedSlot() == autoEatSelectedSlot) {
            mc.player.getInventory().setSelectedSlot(previousSelectedSlot);
        }
        autoEatActive = false;
        autoEatSearchCooldown = 0;
        previousSelectedSlot = -1;
        autoEatSelectedSlot = -1;
    }

    private static void updatePotion(MinecraftClient mc) {
        // Placeholder: no automatic potion use without explicit slot/effect configuration.
    }

    private static void updateStaffAlerts(MinecraftClient mc) {
        if (!enabled("Staff Alert") || mc.getNetworkHandler() == null || staffAlertCooldown > 0) {
            if (staffAlertCooldown > 0) staffAlertCooldown--;
            return;
        }
        for (var entry : mc.getNetworkHandler().getPlayerList()) {
            String name = entry.getProfile().getName().toLowerCase(java.util.Locale.ROOT);
            if (name.contains("admin") || name.contains("moder") || name.contains("helper") ||
                name.contains("staff")) {
                mc.player.sendMessage(net.minecraft.text.Text.literal("§b[Glass] §fPossible staff online: §e" +
                    entry.getProfile().getName()), false);
                staffAlertCooldown = 20 * 30;
                break;
            }
        }
    }

    private static String formatDuration(long seconds) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        return String.format(java.util.Locale.ROOT, "%02d:%02d", hours, minutes);
    }

    public static boolean enabled(String name) { return MODULES.getOrDefault(name, false); }
    public static void toggle(String name) {
        MODULES.computeIfPresent(name, (k, v) -> !v);
        GlassConfig.save();
    }
}