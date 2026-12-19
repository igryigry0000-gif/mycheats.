package com.example.cheat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class CheatClient implements ClientModInitializer {
    private static KeyBinding menuKey;
    private static final Set<Integer> glowing = new HashSet<>();
    private static boolean warned = false;

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Открыть меню", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Singleplayer Cheats"));
        ClientTickEvents.END_CLIENT_TICK.register(CheatClient::tick);
    }

    private static void tick(MinecraftClient mc) {
        ConfigSync.poll(mc.isInSingleplayer() && mc.world != null);
        while (menuKey.wasPressed()) {
            mc.setScreen(new CheatScreen());
        }

        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            glowing.clear();
            return;
        }

        if (!mc.isInSingleplayer()) {
            clearGlow(mc);
            if (!warned && (Settings.aim || Settings.aura || Settings.esp)) {
                p.sendMessage(Text.literal("§c[Cheats] Отключено: это не одиночный мир"), false);
                warned = true;
            }
            return;
        }
        warned = false;

        updateEsp(mc, p);

        if (Settings.aim || Settings.aura) {
            LivingEntity target = findTarget(mc, p, Settings.range);
            if (target != null) {
                if (Settings.aim) aimAt(p, target);
                boolean onTarget = !Settings.aim || Settings.rotMode == 0 || lookError(p, target) <= 10f;
                if (Settings.aura && onTarget && p.getAttackCooldownProgress(0.5f) >= 1.0f) {
                    mc.interactionManager.attackEntity(p, target);
                    p.swingHand(Hand.MAIN_HAND);
                }
            }
        }
    }

    private static boolean validTarget(ClientPlayerEntity p, Entity e) {
        if (!(e instanceof LivingEntity le) || e == p || !le.isAlive()) return false;
        boolean isPlayer = e instanceof PlayerEntity;
        return switch (Settings.targetMode) {
            case 1 -> isPlayer;
            case 2 -> !isPlayer;
            default -> true;
        };
    }

    private static LivingEntity findTarget(MinecraftClient mc, ClientPlayerEntity p, float range) {
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!validTarget(p, e)) continue;
            double d = p.distanceTo(e);
            if (d <= range && d < bestDist) {
                bestDist = d;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    private static float[] angleDelta(ClientPlayerEntity p, LivingEntity t) {
        Vec3d from = p.getEyePos();
        Vec3d to = t.getPos().add(0, t.getHeight() * 0.65, 0);
        Vec3d d = to.subtract(from);
        float yaw = (float) (Math.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0f;
        float pitch = (float) -(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0 / Math.PI);
        return new float[]{MathHelper.wrapDegrees(yaw - p.getYaw()), pitch - p.getPitch()};
    }

    private static float lookError(ClientPlayerEntity p, LivingEntity t) {
        float[] a = angleDelta(p, t);
        return (float) Math.hypot(a[0], a[1]);
    }

    private static void aimAt(ClientPlayerEntity p, LivingEntity t) {
        float[] a = angleDelta(p, t);
        float dyaw = a[0], dpitch = a[1], dy, dp;

        if (Settings.rotMode == 0) {
            float k = MathHelper.clamp(Settings.aimSmooth, 0.05f, 1.0f);
            dy = dyaw * k;
            dp = dpitch * k;
        } else {
            float err = (float) Math.hypot(dyaw, dpitch);
            // Neural: скорость растёт с углом и плавно падает у цели (ease-out); Плавная: постоянный предел
            float k = Settings.rotMode == 2 ? MathHelper.clamp(err / 45f, 0.12f, 1f) : 1f;
            float step = Math.min(err, Settings.turnSpeed * k);
            if (err > 0.001f) {
                dy = dyaw / err * step;
                dp = dpitch / err * step;
            } else {
                dy = 0;
                dp = 0;
            }
        }
        p.setYaw(p.getYaw() + dy);
        p.setPitch(MathHelper.clamp(p.getPitch() + dp, -90f, 90f));
    }

    private static void updateEsp(MinecraftClient mc, ClientPlayerEntity p) {
        Set<Integer> wanted = new HashSet<>();
        if (Settings.esp) {
            for (Entity e : mc.world.getEntities()) {
                if (validTarget(p, e) && p.distanceTo(e) <= Settings.espRange) {
                    e.setGlowing(true);
                    wanted.add(e.getId());
                }
            }
        }
        for (int id : glowing) {
            if (!wanted.contains(id)) {
                Entity e = mc.world.getEntityById(id);
                if (e != null) e.setGlowing(false);
            }
        }
        glowing.clear();
        glowing.addAll(wanted);
    }

    private static void clearGlow(MinecraftClient mc) {
        if (mc.world != null) {
            for (int id : glowing) {
                Entity e = mc.world.getEntityById(id);
                if (e != null) e.setGlowing(false);
            }
        }
        glowing.clear();
    }
}
