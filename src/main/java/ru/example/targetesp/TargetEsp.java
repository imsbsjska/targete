package ru.example.targetesp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

/** Порт drawTargetESP / targetESPSPos / ColVecsWithEnt из ESP.java (режим Shape, текстура TriangleStipple). */
public final class TargetEsp {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(TargetEspClient.MOD_ID, "textures/gui/trianglestipple.png");
    private static final long TARGET_TIMEOUT_MS = 3000;

    // Настройки (в оригинале: Target color = Client / Pick color / Pick color & hurt)
    public enum ColorMode { CLIENT, PICK, PICK_HURT }
    public static ColorMode colorMode = ColorMode.PICK_HURT;
    public static int pickNormal = argb(240, 62, 139, 255);
    public static int pickHurt = argb(255, 255, 61, 84);
    private static final int CLIENT_1 = argb(255, 62, 139, 255);
    private static final int CLIENT_2 = argb(255, 170, 80, 255);

    private static LivingEntity target;
    private static long lastHitMs;
    private static float alpha;         // плавная анимация появления/исчезновения (AnimationUtils)
    private static long lastFrameNs = System.nanoTime();
    private static final int randomIndex = (int) (50000 * Math.random());

    private TargetEsp() {}

    public static void setTarget(LivingEntity e) {
        if (e != Minecraft.getInstance().player) {
            target = e;
            lastHitMs = System.currentTimeMillis();
        }
    }

    public static void tick() {
        if (target != null && (!target.isAlive() || target.isRemoved()
                || System.currentTimeMillis() - lastHitMs > TARGET_TIMEOUT_MS)) {
            // alpha сам уйдёт в 0, цель держим пока не угаснет
            if (alpha < 0.01f) target = null;
        }
    }

    private static boolean active() {
        return target != null && target.isAlive() && !target.isRemoved()
                && System.currentTimeMillis() - lastHitMs <= TARGET_TIMEOUT_MS;
    }

    public static void render(GuiGraphicsExtractor g, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = Math.min((now - lastFrameNs) / 1.0e9f, 0.1f);
        lastFrameNs = now;

        float to = active() ? 1f : 0f;
        alpha += (to - alpha) * (1f - (float) Math.exp(-dt * 6f));
        if (target == null || mc.player == null || alpha < 0.02f) return;

        // targetESPSPos: центр по половине высоты
        Vec3 p = target.getPosition(partialTick);
        double height = target.getBbHeight() / (target.isBaby() ? 1.75 : 1.0) / 2.0;
        float[] s = Projection.toScreen(new Vec3(p.x, p.y + height, p.z), partialTick);
        if (s == null) return;

        // drawTargets2D: масштаб от дистанции
        float dst = mc.player.distanceTo(target);
        float scale = (1f - clamp(Math.abs(dst - 6f) / 60f, 0f, 0.75f)) * alpha;

        // drawTargetESP: анимации размера и поворота
        long millis = System.currentTimeMillis() + randomIndex * 400L;
        double angle = clamp((Math.sin(millis / 150.0) + 1.0) / 2.0 * 30.0, 0, 30);
        double scaled = clamp((Math.sin(millis / 500.0) + 1.0) / 2.0, 0.8, 1.0);
        double rotate = clamp((Math.sin(millis / 1000.0) + 1.0) / 2.0 * 360.0, 0, 360);
        rotate = 0 - (angle - 15.0) + rotate;   // TriangleStipple: без +45

        float size = 128f * scale * (float) scaled;
        int color = withAlpha(targetColor(randomIndex), alpha);

        Matrix3x2fStack m = g.pose();
        m.pushMatrix();
        m.translate(s[0], s[1]);
        m.rotate((float) Math.toRadians(rotate));
        m.scale(size / 256f, size / 256f);
        m.translate(-128f, -128f);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0f, 0f, 256, 256, 256, 256, color);
        m.popMatrix();
    }

    private static int targetColor(int index) {
        // "Client": плавный градиент между двумя цветами
        double t = (Math.sin((System.currentTimeMillis() + index) / 700.0) + 1) / 2;
        int client = mix(CLIENT_1, CLIENT_2, (float) t);
        return switch (colorMode) {
            case CLIENT -> client;
            case PICK -> pickNormal;
            case PICK_HURT -> mix(pickNormal, pickHurt, target.hurtTime / 10f);
        };
    }

    // ---- utils ----
    private static double clamp(double v, double a, double b) { return Math.max(a, Math.min(b, v)); }
    private static float clamp(float v, float a, float b) { return Math.max(a, Math.min(b, v)); }
    static int argb(int a, int r, int g, int b) { return (a << 24) | (r << 16) | (g << 8) | b; }
    private static int withAlpha(int c, float mul) {
        int a = (int) (((c >>> 24) & 255) * clamp(mul, 0f, 1f));
        return (a << 24) | (c & 0xFFFFFF);
    }
    private static int mix(int c1, int c2, float t) {
        t = clamp(t, 0f, 1f);
        int a = (int) (((c1 >>> 24) & 255) * (1 - t) + ((c2 >>> 24) & 255) * t);
        int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return argb(a, r, g, b);
    }
}
