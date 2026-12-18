package ru.example.targetesp;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public class TargetEspClient implements ClientModInitializer {
    public static final String MOD_ID = "targetesp";

    @Override
    public void onInitializeClient() {
        // Цель = существо, которое ты ударил (замена HitAura.TARGET из исходника)
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity living) {
                TargetEsp.setTarget(living);
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> TargetEsp.tick());
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(MOD_ID, "target_esp"),
                (graphics, deltaTracker) -> TargetEsp.render(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
    }
}
