package com.flamecart;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class FlameCart implements ClientModInitializer {
    private final Set<Integer> done = new HashSet<>();
    private boolean enabled = true;
    private BlockPos railPos;
    private int step, wait, clock;
    private String[] last = {"-", "-", "-"};
    private String status = "Waiting for arrow...";
    private int oldSlot = -1;

    @Override
    public void onInitializeClient() {
        Config.load();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("flamecart", "hud"), (g, delta) -> hud(g));
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Toggle Flame Cart", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) {
                enabled = !enabled;
                if (mc.player != null) mc.player.displayClientMessage(
                        Component.literal("Flame Cart: " + (enabled ? "ON" : "OFF")), true);
            }
            if (mc.player == null || mc.level == null) {
                done.clear();
                step = 0;
                return;
            }
            if (step > 0) run(mc);
            else if (enabled && mc.screen == null) track(mc);
        });
    }

    private void track(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof AbstractArrow arrow) || done.contains(e.getId())) continue;
            if (arrow.getDeltaMovement().lengthSqr() < 0.01) continue;

            boolean isMine = arrow.getOwner() == mc.player
                    || (arrow.tickCount <= 5 && arrow.distanceToSqr(mc.player) < 12.0);
            if (!isMine) continue;

            boolean isFlame = arrow.isOnFire() || arrow.getRemainingFireTicks() > 0
                    || mc.player.getMainHandItem().is(Items.BOW) || mc.player.getOffhandItem().is(Items.BOW);
            if (!isFlame) {
                status = "Arrow not on fire";
                continue;
            }

            BlockHitResult hit = predict(mc, arrow);
            if (hit == null) {
                status = "No landing block predicted";
                continue;
            }

            BlockPos target = hit.getBlockPos().relative(hit.getDirection());
            BlockPos below = target.below();
            if (!mc.level.getBlockState(target).canBeReplaced()
                    || !mc.level.getBlockState(below).isFaceSturdy(mc.level, below, Direction.UP)) {
                status = "Invalid block at landing";
                continue;
            }

            Vec3 click = Vec3.atBottomCenterOf(target);
            double dist = mc.player.getEyePosition().distanceTo(click);
            if (dist > 4.5) {
                status = String.format("Too far (%.1f / 4.5m)", dist);
                continue;
            }

            int rail = findRail(mc);
            int cart = find(mc, Items.TNT_MINECART);
            if (rail < 0 || cart < 0) {
                status = "Missing Rail or TNT Cart in hotbar";
                return;
            }

            oldSlot = mc.player.getInventory().getSelectedSlot();
            railPos = target;
            done.add(e.getId());
            step = 1;
            wait = Config.railDelay;
            clock = 0;
            last = new String[]{"-", "-", "-"};
            status = "Placing at " + target.toShortString();
            run(mc);
            return;
        }
    }

    private void run(Minecraft mc) {
        while (step > 0 && wait <= 0) {
            if (step == 1) {
                int rail = findRail(mc);
                if (rail < 0) { step = 0; return; }
                BlockPos below = railPos.below();
                use(mc, rail, new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false));
                last[0] = "t+" + clock;
                step = 2;
                wait = Config.cartDelay;
            } else if (step == 2) {
                int cart = find(mc, Items.TNT_MINECART);
                if (cart >= 0) {
                    Vec3 click = Vec3.atBottomCenterOf(railPos).add(0, 0.0625, 0);
                    use(mc, cart, new BlockHitResult(click, Direction.UP, railPos, false));
                    last[1] = "t+" + clock;
                }
                step = 3;
                wait = Config.backDelay;
            } else {
                setSlot(mc, oldSlot);
                last[2] = "t+" + clock;
                status = "Done!";
                step = 0;
            }
        }
        wait--;
        clock++;
    }

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.hud || mc.player == null || mc.options.hideGui) return;
        String[] lines = {
            "Flame Cart: " + (enabled ? "ON" : "OFF"),
            "Status: " + status,
            "Rail: wait " + Config.railDelay + "t | last " + last[0],
            "TNT cart: wait " + Config.cartDelay + "t | last " + last[1],
            "Swap back: wait " + Config.backDelay + "t | last " + last[2]
        };
        boolean right = Config.corner % 2 == 1, bottom = Config.corner >= 2;
        int y = bottom ? g.guiHeight() - 60 - lines.length * 10 : 6;
        for (String line : lines) {
            int x = right ? g.guiWidth() - mc.font.width(line) - 6 : 6;
            g.drawString(mc.font, line, x, y, 0xFFFFAA00);
            y += 10;
        }
    }

    private BlockHitResult predict(Minecraft mc, AbstractArrow arrow) {
        Vec3 pos = arrow.position();
        Vec3 vel = arrow.getDeltaMovement();
        for (int i = 0; i < 200; i++) {
            Vec3 next = pos.add(vel);
            BlockHitResult hit = mc.level.clip(new ClipContext(
                    pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow));
            if (hit.getType() == HitResult.Type.BLOCK) return hit;
            pos = next;
            vel = vel.scale(0.99).add(0, -0.05, 0);
        }
        return null;
    }

    private int findRail(Minecraft mc) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.is(Items.RAIL) || stack.is(Items.POWERED_RAIL)
                    || stack.is(Items.DETECTOR_RAIL) || stack.is(Items.ACTIVATOR_RAIL)) {
                return i;
            }
        }
        return -1;
    }

    private int find(Minecraft mc, Item item) {
        for (int i = 0; i < 9; i++)
            if (mc.player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }

    private void setSlot(Minecraft mc, int slot) {
        if (slot < 0 || slot > 8) return;
        if (mc.player.getInventory().getSelectedSlot() != slot) {
            mc.player.getInventory().setSelectedSlot(slot);
            if (mc.getConnection() != null) {
                mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
            }
        }
    }

    private void use(Minecraft mc, int slot, BlockHitResult hit) {
        setSlot(mc, slot);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }
}
