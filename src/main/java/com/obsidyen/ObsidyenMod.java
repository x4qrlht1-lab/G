package com.obsidyen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class ObsidyenMod implements ClientModInitializer {
    private static KeyBinding key;

    // 0 = bosta, 1 = obsidyen koy, 2 = kristal koy, 3 = eski slota don
    private int stage = 0;
    private int oldSlot = 0;
    private BlockPos obsPos = null;
    private Direction face = null;
    private boolean needObsidian = true;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Obsidyen + Kristal koy", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "Obsidyen Kolay"));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private int findSlot(ClientPlayerEntity p, Item item) {
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    private void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) { stage = 0; return; }

        if (stage == 0) {
            while (key.wasPressed()) {
                if (mc.currentScreen != null) continue;
                if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) continue;
                var state = mc.world.getBlockState(hit.getBlockPos());
                if (state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.BEDROCK)) {
                    // direkt kristal koy
                    obsPos = hit.getBlockPos();
                    needObsidian = false;
                    if (findSlot(p, Items.END_CRYSTAL) < 0) continue;
                    oldSlot = p.getInventory().selectedSlot;
                    stage = 2;
                } else {
                    if (findSlot(p, Items.OBSIDIAN) < 0) continue;
                    obsPos = hit.getBlockPos().offset(hit.getSide());
                    face = hit.getSide();
                    needObsidian = true;
                    oldSlot = p.getInventory().selectedSlot;
                    stage = 1;
                }
                break;
            }
            if (stage == 0) return;
        }

        if (stage == 1) {
            if (mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
                int s = findSlot(p, Items.OBSIDIAN);
                if (s >= 0) {
                    p.getInventory().selectedSlot = s;
                    mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, hit);
                    p.swingHand(Hand.MAIN_HAND);
                }
            }
            stage = 2;
            return;
        }

        if (stage == 2) {
            int s = findSlot(p, Items.END_CRYSTAL);
            boolean obsOk = mc.world.getBlockState(obsPos).isOf(Blocks.OBSIDIAN)
                    || mc.world.getBlockState(obsPos).isOf(Blocks.BEDROCK);
            if (s >= 0 && obsOk
                    && mc.world.isAir(obsPos.up()) && mc.world.isAir(obsPos.up(2))) {
                p.getInventory().selectedSlot = s;
                BlockHitResult h = new BlockHitResult(
                        Vec3d.ofCenter(obsPos).add(0, 0.5, 0), Direction.UP, obsPos, false);
                mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, h);
                p.swingHand(Hand.MAIN_HAND);
            }
            stage = 3;
            return;
        }

        if (stage == 3) {
            p.getInventory().selectedSlot = oldSlot;
            stage = 0;
        }
    }
}
