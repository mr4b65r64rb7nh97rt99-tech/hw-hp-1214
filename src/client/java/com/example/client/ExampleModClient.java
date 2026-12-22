package com.example;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.*;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.UUID;

public class ExampleModClient implements ClientModInitializer {

    private UUID lastTargetUuid;
    private int holdTicks = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (holdTicks > 0) holdTicks--;
            if (client.player == null || client.world == null) return;

            HitResult hit = client.crosshairTarget;
            if (hit != null && hit.getType() == HitResult.Type.ENTITY) {
                EntityHitResult entityHit = (EntityHitResult) hit;
                if (entityHit.getEntity() instanceof PlayerEntity target && !target.equals(client.player)) {
                    lastTargetUuid = target.getUuid();
                    holdTicks = 60;
                }
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.world == null || client.options.hudHidden) return;

            PlayerEntity target = resolveTarget(client);
            if (target == null) return;

            Integer hp = readScoreboardHp(client.world.getScoreboard(), target);
            if (hp == null) return;

            int w = client.getWindow().getScaledWidth();
            int h = client.getWindow().getScaledHeight();
            String label = "§c❤ §f" + hp;
            int textW = client.textRenderer.getWidth(label);

            drawContext.drawTextWithShadow(
                client.textRenderer,
                Text.literal(label),
                (w - textW) / 2,
                (h / 2) + 12,
                0xFFFFFF
            );
        });
    }

    private PlayerEntity resolveTarget(MinecraftClient client) {
        HitResult hit = client.crosshairTarget;
        if (hit != null && hit.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) hit;
            if (entityHit.getEntity() instanceof PlayerEntity p && !p.equals(client.player)) {
                return p;
            }
        }
        if (holdTicks > 0 && lastTargetUuid != null && client.world != null) {
            for (PlayerEntity p : client.world.getPlayers()) {
                if (p.getUuid().equals(lastTargetUuid)) return p;
            }
        }
        return null;
    }

    private Integer readScoreboardHp(Scoreboard scoreboard, PlayerEntity target) {
        ScoreboardDisplaySlot[] slots = {
            ScoreboardDisplaySlot.BELOW_NAME,
            ScoreboardDisplaySlot.PLAYER_LIST,
            ScoreboardDisplaySlot.SIDEBAR
        };

        ScoreHolder holder = ScoreHolder.fromName(target.getNameForScoreboard());

        for (ScoreboardDisplaySlot slot : slots) {
            ScoreboardObjective obj = scoreboard.getObjectiveForSlot(slot);
            if (obj == null) continue;

            ReadableScoreboardScore score = scoreboard.getScore(holder, obj);
            if (score != null) {
                return score.getScore();
            }
        }
        return null;
    }
}
