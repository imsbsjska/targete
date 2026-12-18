package ru.example.targetesp;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** World -> GUI проекция вручную (без OpenGL/GLU, т.к. в 26.2 сырой GL не поддерживается). */
public final class Projection {
    private Projection() {}

    /** @return {x, y} в GUI-координатах или null, если точка за камерой */
    public static float[] toScreen(Vec3 world) {
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.getMainCamera();

        // !!! Если здесь ошибка компиляции — это единственное место, где имена могут отличаться
        // (position()/yRot()/xRot() у Camera). Поправь по подсказке IDE.
        Vec3 pos = cam.position();
        double yaw = Math.toRadians(cam.yRot());
        double pitch = Math.toRadians(cam.xRot());

        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;

        double dx = world.x - pos.x, dy = world.y - pos.y, dz = world.z - pos.z;
        double zc = dx * fx + dy * fy + dz * fz;
        if (zc < 0.05) return null;
        double xc = dx * rx + dy * ry + dz * rz;
        double yc = dx * ux + dy * uy + dz * uz;

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double aspect = (double) w / h;
        double ndcX = xc / (zc * tanHalf * aspect);
        double ndcY = yc / (zc * tanHalf);
        return new float[]{(float) ((ndcX + 1) / 2 * w), (float) ((1 - ndcY) / 2 * h)};
    }
}
