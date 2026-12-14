package de.paras.zockhilfe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Hit-Effekte (Ring, Doppelring, Kuppel, Spirale, Saeule, Funken, Puls, Stern, Tornado, Doppelhelix, Wellenring, Quadrat, Bluete) fuer Hits, Mace-Hits und Totem-Pops. */
public final class Shockwave {
	private static final class Wave {
		final double x, y, z;
		final Config.HitProfile p;
		int age;
		final double[] sparkAngle = new double[24];
		final double[] sparkLift = new double[24];
		Wave(double x, double y, double z, Config.HitProfile p, Random r) {
			this.x = x; this.y = y; this.z = z; this.p = p;
			for (int i = 0; i < sparkAngle.length; i++) {
				sparkAngle[i] = r.nextDouble() * Math.PI * 2;
				sparkLift[i] = 0.2 + r.nextDouble() * 0.9;
			}
		}
	}

	private static final List<Wave> WAVES = new ArrayList<>();
	private static final Random RNG = new Random();
	private static int tick;

	private Shockwave() {}

	public static void onAttack(Player player, Entity target) {
		Config c = Config.get();
		if (!c.hitTweaks) return;
		Minecraft mc = Minecraft.getInstance();
		if (player != mc.player) return;
		if (!(target instanceof LivingEntity) || !target.isAttackable()) return;
		boolean mace = player.getMainHandItem().is(Items.MACE);
		Config.HitProfile p = (mace && c.mace.enabled) ? c.mace : c.hits;
		if (!p.enabled) return;
		if (p == c.hits) {
			if (p.filter == 1 && !(target instanceof Player)) return;
			if (p.filter == 2 && !(target instanceof Enemy)) return;
		}
		WAVES.add(new Wave(target.getX(), target.getY() + 0.1, target.getZ(), p, RNG));
	}

	/** Wird aufgerufen, wenn irgendwo ein Totem platzt (Entity-Event 35). */
	public static void onTotemPop(Entity e) {
		Config c = Config.get();
		if (!c.hitTweaks || !c.pop.enabled || e == null) return;
		boolean self = e == Minecraft.getInstance().player;
		if (c.pop.filter == 1 && self) return;
		if (c.pop.filter == 2 && !self) return;
		WAVES.add(new Wave(e.getX(), e.getY() + 0.1, e.getZ(), c.pop, RNG));
	}

	public static void clientTick(Minecraft mc) {
		tick++;
		ClientLevel level = mc.level;
		if (level == null) { WAVES.clear(); return; }
		Iterator<Wave> it = WAVES.iterator();
		while (it.hasNext()) {
			Wave w = it.next();
			w.age++;
			int dur = Math.max(4, w.p.duration);
			if (w.age > dur) { it.remove(); continue; }
			double t = (double) w.age / dur;
			double eased = 1 - Math.pow(1 - t, 3);
			if (w.p.sparks || w.p.effect == 5) spawnSparks(level, w, eased);
		}
	}

	private static int colorFor(Config.HitProfile p, double hueShift) {
		if (!p.rainbow) return p.color & 0xFFFFFF;
		return hsv((float) (((hueShift + tick * 0.03) % 1.0 + 1.0) % 1.0));
	}

	private static void dust(ClientLevel level, double x, double y, double z, int rgb, float size) {
		level.addParticle(new DustParticleOptions(rgb, size), x, y, z, 0, 0, 0);
	}

	private static void spawnSparks(ClientLevel level, Wave w, double eased) {
		Config.HitProfile p = w.p;
		boolean main = p.effect == 5;
		double r = Math.max(0.3, p.range * (main ? 0.9 : 0.55) * eased);
		int n = main ? w.sparkAngle.length : 12;
		for (int i = 0; i < n; i++) {
			double a = w.sparkAngle[i];
			double lift = w.sparkLift[i] * eased * (main ? 2.0 : 1.4);
			dust(level, w.x + Math.cos(a) * r, w.y + 0.3 + lift, w.z + Math.sin(a) * r,
					colorFor(p, i / (double) n), Math.max(0.3f, p.thickness * 0.6f));
		}
	}

	// ------------------------------------------------------------ Welt-Rendering

	public static void render(WorldRenderContext ctx) {
		Config c = Config.get();
		if (WAVES.isEmpty() || !c.hitTweaks) return;
		Minecraft mc = Minecraft.getInstance();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 cam = ctx.worldState().cameraRenderState.pos;

		PoseStack ps = ctx.matrices();
		ps.pushPose();
		ps.translate(-cam.x, -cam.y, -cam.z);
		Matrix4f m = ps.last().pose();
		VertexConsumer vc = ctx.consumers().getBuffer(RenderTypes.debugFilledBox());

		for (Wave w : WAVES) {
			Config.HitProfile p = w.p;
			if (p.effect == 5) continue; // Funken sind reine Partikel
			int dur = Math.max(4, p.duration);
			double t = Math.min(1.0, (w.age + partial) / dur);
			double eased = 1 - Math.pow(1 - t, 3);
			float alpha = (float) (p.opacity / 100.0 * (1 - t * t));
			double width = 0.07 + 0.11 * p.thickness;
			double r = p.range * eased;
			switch (p.effect) {
				case 1 -> {
					band(vc, m, w.x, w.y, w.z, r, width, alpha, p.color, p.rainbow);
					double t2 = Math.max(0, t - 0.25) / 0.75;
					band(vc, m, w.x, w.y + 0.02, w.z, p.range * 0.7 * (1 - Math.pow(1 - t2, 3)), width * 0.8, alpha, p.color, p.rainbow);
				}
				case 2 -> {
					for (int k = 0; k < 3; k++) {
						double phi = Math.toRadians(k * 28);
						band(vc, m, w.x, w.y + Math.sin(phi) * r * 0.7, w.z, r * Math.cos(phi), width, alpha * (1 - k * 0.2f), p.color, p.rainbow);
					}
				}
				case 3 -> spiral(vc, m, w.x, w.y, w.z, r, width, alpha, p, t);
				case 4 -> {
					beam(vc, m, w.x, w.y, w.z, width * 2.6, p.range * 0.9 * eased, alpha, p.color, p.rainbow);
					band(vc, m, w.x, w.y, w.z, Math.max(0.2, r * 0.45), width, alpha, p.color, p.rainbow);
				}
				case 6 -> {
					for (int k = 0; k < 3; k++) {
						double tt = Math.max(0, Math.min(1, t * 1.5 - k * 0.22));
						double ee = 1 - Math.pow(1 - tt, 2);
						band(vc, m, w.x, w.y + 0.01 * k, w.z, p.range * ee, width, (float) (p.opacity / 100.0 * (1 - tt)), p.color, p.rainbow);
					}
				}
				case 7 -> {
					rays(vc, m, w.x, w.y, w.z, r, width, alpha, p, 8, t * 0.6);
					band(vc, m, w.x, w.y, w.z, Math.max(0.2, r * 0.35), width * 0.7, alpha, p.color, p.rainbow);
				}
				case 8 -> {
					for (int k = 0; k < 6; k++) {
						double f = k / 5.0;
						double rr = Math.max(0.2, (0.25 + f * 0.9) * p.range * 0.45 * eased);
						double yy = w.y + f * p.range * 0.55 * eased;
						double sway = Math.sin(t * 9 + k) * 0.08 * f;
						band(vc, m, w.x + sway, yy, w.z + Math.cos(t * 9 + k) * 0.08 * f, rr, width * 0.6, alpha * (float) (1 - f * 0.4), p.color, p.rainbow);
					}
				}
				case 9 -> {
					helix(vc, m, w.x, w.y, w.z, Math.max(0.35, p.range * 0.3), p.range * 0.8 * eased, width, alpha, p, t, 0);
					helix(vc, m, w.x, w.y, w.z, Math.max(0.35, p.range * 0.3), p.range * 0.8 * eased, width, alpha, p, t, Math.PI);
				}
				case 10 -> path(vc, m, w.x, w.y, w.z, a -> r * (1 + 0.12 * Math.sin(a * 7 + t * 10)), width, alpha, p);
				case 11 -> {
					double rot = t * 1.6;
					path(vc, m, w.x, w.y, w.z, a -> r / Math.max(Math.abs(Math.cos(a - rot)), Math.abs(Math.sin(a - rot))) * 0.85, width, alpha, p);
				}
				case 12 -> path(vc, m, w.x, w.y, w.z, a -> r * (0.45 + 0.55 * Math.abs(Math.cos(a * 3 + t * 2))), width, alpha, p);
				default -> band(vc, m, w.x, w.y, w.z, r, width, alpha, p.color, p.rainbow);
			}
		}
		ps.popPose();
	}

	/** Flaches Ring-Band (Kern + weicher Schein), beidseitig sichtbar. */
	public static void band(VertexConsumer vc, Matrix4f m, double cx, double y, double cz, double r, double width, float alpha, int color, boolean rainbow) {
		if (r < 0.15) return;
		final int seg = 72;
		for (int pass = 0; pass < 2; pass++) {
			double wd = pass == 0 ? width * 3.0 : width;
			float a = pass == 0 ? alpha * 0.22f : alpha;
			double in = Math.max(0.01, r - wd), out = r + wd * 0.35;
			float fy = (float) (y + 0.04 + pass * 0.01);
			for (int i = 0; i < seg; i++) {
				double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
				int rgb = rainbow ? hsv((float) (((a0 / (Math.PI * 2)) + tick * 0.03) % 1.0)) : (color & 0xFFFFFF);
				int col = argb(a, rgb);
				float x0i = (float) (cx + Math.cos(a0) * in), z0i = (float) (cz + Math.sin(a0) * in);
				float x0o = (float) (cx + Math.cos(a0) * out), z0o = (float) (cz + Math.sin(a0) * out);
				float x1i = (float) (cx + Math.cos(a1) * in), z1i = (float) (cz + Math.sin(a1) * in);
				float x1o = (float) (cx + Math.cos(a1) * out), z1o = (float) (cz + Math.sin(a1) * out);
				quad2(vc, m, x0i, fy, z0i, x0o, fy, z0o, x1o, fy, z1o, x1i, fy, z1i, col, col, col, col);
			}
		}
	}

	/** Spirale: ein Band, das sich nach aussen dreht. */
	private static void spiral(VertexConsumer vc, Matrix4f m, double cx, double y, double cz, double r, double width, float alpha, Config.HitProfile p, double t) {
		if (r < 0.2) return;
		final int n = 80;
		double prevX = cx, prevZ = cz, prevY = y;
		for (int i = 1; i <= n; i++) {
			double f = i / (double) n;
			double ang = f * Math.PI * 5 + t * 5;
			double rr = r * f;
			double x = cx + Math.cos(ang) * rr, z = cz + Math.sin(ang) * rr, yy = y + 0.05 + f * 0.7 * t;
			double dx = x - prevX, dz = z - prevZ, len = Math.max(1e-4, Math.sqrt(dx * dx + dz * dz));
			double px = -dz / len * width * 0.8, pz = dx / len * width * 0.8;
			int rgb = p.rainbow ? hsv((float) ((f + tick * 0.03) % 1.0)) : (p.color & 0xFFFFFF);
			int col = argb(alpha * (float) (0.4 + 0.6 * f), rgb);
			quad2(vc, m, (float) (prevX - px), (float) prevY, (float) (prevZ - pz), (float) (prevX + px), (float) prevY, (float) (prevZ + pz),
					(float) (x + px), (float) yy, (float) (z + pz), (float) (x - px), (float) yy, (float) (z - pz), col, col, col, col);
			prevX = x; prevZ = z; prevY = yy;
		}
	}

	/** Flache Linie, deren Abstand zur Mitte vom Winkel abhaengt (Wellenring, Quadrat, Bluete). */
	private static void path(VertexConsumer vc, Matrix4f m, double cx, double y, double cz,
							 java.util.function.DoubleUnaryOperator radius, double width, float alpha, Config.HitProfile p) {
		final int seg = 120;
		float fy = (float) (y + 0.05);
		double hw = width * 0.6;
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
			double r0 = radius.applyAsDouble(a0), r1 = radius.applyAsDouble(a1);
			if (r0 < 0.15 && r1 < 0.15) continue;
			int rgb = p.rainbow ? hsv((float) (((a0 / (Math.PI * 2)) + tick * 0.03) % 1.0)) : (p.color & 0xFFFFFF);
			int col = argb(alpha, rgb);
			float x0i = (float) (cx + Math.cos(a0) * (r0 - hw)), z0i = (float) (cz + Math.sin(a0) * (r0 - hw));
			float x0o = (float) (cx + Math.cos(a0) * (r0 + hw)), z0o = (float) (cz + Math.sin(a0) * (r0 + hw));
			float x1i = (float) (cx + Math.cos(a1) * (r1 - hw)), z1i = (float) (cz + Math.sin(a1) * (r1 - hw));
			float x1o = (float) (cx + Math.cos(a1) * (r1 + hw)), z1o = (float) (cz + Math.sin(a1) * (r1 + hw));
			quad2(vc, m, x0i, fy, z0i, x0o, fy, z0o, x1o, fy, z1o, x1i, fy, z1i, col, col, col, col);
		}
	}

	/** Stern: flache Strahlen, die von der Mitte nach aussen schiessen und spitz zulaufen. */
	private static void rays(VertexConsumer vc, Matrix4f m, double cx, double y, double cz, double r, double width,
							 float alpha, Config.HitProfile p, int count, double spin) {
		if (r < 0.2) return;
		float fy = (float) (y + 0.05);
		for (int k = 0; k < count * 2; k++) {
			boolean longRay = k % 2 == 0;
			double a = Math.PI * 2 * k / (count * 2) + spin;
			double len = longRay ? r : r * 0.6;
			double in = r * 0.15;
			double bw = width * (longRay ? 1.6 : 1.1);
			double ca = Math.cos(a), sa = Math.sin(a), px = -sa * bw, pz = ca * bw;
			int rgb = p.rainbow ? hsv((float) ((k / (double) (count * 2) + tick * 0.03) % 1.0)) : (p.color & 0xFFFFFF);
			int base = argb(alpha, rgb), tip = argb(alpha * 0.25f, rgb);
			float bx = (float) (cx + ca * in), bz = (float) (cz + sa * in);
			float tx = (float) (cx + ca * len), tz = (float) (cz + sa * len);
			quad2(vc, m, (float) (bx - px), fy, (float) (bz - pz), (float) (bx + px), fy, (float) (bz + pz),
					tx, fy, tz, tx, fy, tz, base, base, tip, tip);
		}
	}

	/** Spirale, die senkrecht um das Ziel nach oben laeuft (fuer die Doppelhelix). */
	private static void helix(VertexConsumer vc, Matrix4f m, double cx, double y, double cz, double rad, double h,
							  double width, float alpha, Config.HitProfile p, double t, double phase) {
		if (h < 0.1) return;
		final int n = 60;
		double hw = width * 0.7;
		double pxp = 0, pzp = 0, pyp = 0;
		for (int i = 0; i <= n; i++) {
			double f = i / (double) n;
			double ang = f * Math.PI * 4 + t * 8 + phase;
			double x = cx + Math.cos(ang) * rad, z = cz + Math.sin(ang) * rad, yy = y + 0.05 + f * h;
			if (i > 0) {
				int rgb = p.rainbow ? hsv((float) ((f + tick * 0.03) % 1.0)) : (p.color & 0xFFFFFF);
				int col = argb(alpha * (float) (1 - f * 0.6), rgb);
				quad2(vc, m, (float) pxp, (float) (pyp - hw), (float) pzp, (float) pxp, (float) (pyp + hw), (float) pzp,
						(float) x, (float) (yy + hw), (float) z, (float) x, (float) (yy - hw), (float) z, col, col, col, col);
			}
			pxp = x; pzp = z; pyp = yy;
		}
	}

	/** Senkrechter Lichtstrahl (Saeule), nach oben ausgeblendet. */
	private static void beam(VertexConsumer vc, Matrix4f m, double cx, double y, double cz, double rad, double h, float alpha, int color, boolean rainbow) {
		if (h < 0.1) return;
		final int seg = 16;
		for (int i = 0; i < seg; i++) {
			double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
			int rgb = rainbow ? hsv((float) (((a0 / (Math.PI * 2)) + tick * 0.03) % 1.0)) : (color & 0xFFFFFF);
			int bot = argb(alpha, rgb), top = argb(0f, rgb);
			float x0 = (float) (cx + Math.cos(a0) * rad), z0 = (float) (cz + Math.sin(a0) * rad);
			float x1 = (float) (cx + Math.cos(a1) * rad), z1 = (float) (cz + Math.sin(a1) * rad);
			float yb = (float) y, yt = (float) (y + h);
			quad2(vc, m, x0, yb, z0, x1, yb, z1, x1, yt, z1, x0, yt, z0, bot, bot, top, top);
		}
	}

	static int argb(float alpha, int rgb) {
		return ((int) (Math.max(0f, Math.min(1f, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
	}

	/** Viereck, beide Seiten sichtbar. */
	static void quad2(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
					  float x2, float y2, float z2, float x3, float y3, float z3, int c0, int c1, int c2, int c3) {
		vc.addVertex(m, x0, y0, z0).setColor(c0);
		vc.addVertex(m, x1, y1, z1).setColor(c1);
		vc.addVertex(m, x2, y2, z2).setColor(c2);
		vc.addVertex(m, x3, y3, z3).setColor(c3);
		vc.addVertex(m, x3, y3, z3).setColor(c3);
		vc.addVertex(m, x2, y2, z2).setColor(c2);
		vc.addVertex(m, x1, y1, z1).setColor(c1);
		vc.addVertex(m, x0, y0, z0).setColor(c0);
	}

	/** HSV (s=v=1) nach RGB. */
	public static int hsv(float h) {
		float x = h * 6f;
		int i = (int) x;
		float f = x - i;
		float q = 1 - f;
		float r, g, b;
		switch (i % 6) {
			case 0 -> { r = 1; g = f; b = 0; }
			case 1 -> { r = q; g = 1; b = 0; }
			case 2 -> { r = 0; g = 1; b = f; }
			case 3 -> { r = 0; g = q; b = 1; }
			case 4 -> { r = f; g = 0; b = 1; }
			default -> { r = 1; g = 0; b = q; }
		}
		return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
	}
}
