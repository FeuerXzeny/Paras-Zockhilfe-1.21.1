package de.paras.zockhilfe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Kill-Effekte: Blitz, K.O.-Schriftzug, Seelen, Feuerwerk, Explosion, Konfetti + die festen Effekte aus KillShow. */
public final class KillFx {
	private static final class Kill {
		final double x, y, z;
		final long seed;
		/** Gemerkt beim Kill, damit ein fester Effekt immer zu Ende läuft. */
		final int effect;
		int age;
		Kill(double x, double y, double z, long seed, int effect) { this.x = x; this.y = y; this.z = z; this.seed = seed; this.effect = effect; }
		boolean fixed() { return KillShow.is(effect); }
	}

	private static final List<Kill> KILLS = new ArrayList<>();
	private static final Random RNG = new Random();
	private static final int[] CONFETTI = {0xF472B6, 0x38BDF8, 0x4ADE80, 0xFACC15, 0xFFFFFF, 0xFB923C};
	private static int lastHitId = -1;
	private static int lastHitTick;
	private static int tick;

	private KillFx() {}

	private static int duration(Config.KillProfile p) {
		return Math.max(6, p.duration);
	}

	/** Eigentliche Laenge des Effekts bei Standard-Tempo (Ticks). */
	private static int base(Config.KillProfile p) {
		return switch (p.effect) { case 0 -> 14; case 1 -> 34; case 2 -> 36; case 3 -> 28; case 4 -> 20; default -> 40; };
	}

	/** Merkt sich den zuletzt getroffenen Gegner. */
	public static void noteHit(Player player, Entity target) {
		if (player != Minecraft.getInstance().player || !(target instanceof LivingEntity)) return;
		lastHitId = target.getId();
		lastHitTick = tick;
	}

	/** Entity-Event 3 = Tod. War es der zuletzt getroffene Gegner, startet der Kill-Effekt. */
	public static void onDeath(Entity e) {
		Config.KillProfile p = Config.get().kill;
		Minecraft mc = Minecraft.getInstance();
		if (!p.enabled || e == null || e == mc.player) return;
		if (e.getId() != lastHitId || tick - lastHitTick > 80) return;
		boolean isPlayer = e instanceof Player;
		switch (p.filter) {
			case 1 -> { if (!isPlayer) return; }
			case 2 -> { if (isPlayer) return; }
			case 3 -> { if (!(e instanceof net.minecraft.world.entity.monster.Enemy)) return; }
			default -> { }
		}
		lastHitId = -1;
		KILLS.add(new Kill(e.getX(), e.getY(), e.getZ(), RNG.nextLong(), p.effect));
	}

	private static void dust(ClientLevel level, double x, double y, double z, int rgb, float size) {
		level.addParticle(new DustParticleOptions(rgb & 0xFFFFFF, Math.max(0.3f, size)), x, y, z, 0, 0, 0);
	}

	public static void clientTick(Minecraft mc) {
		tick++;
		ClientLevel level = mc.level;
		if (level == null) { KILLS.clear(); return; }
		Config.KillProfile p = Config.get().kill;
		Iterator<Kill> it = KILLS.iterator();
		while (it.hasNext()) {
			Kill k = it.next();
			k.age++;
			if (k.fixed()) { if (k.age / 20.0 >= KillShow.length(k.effect)) it.remove(); continue; }
			if (k.age > duration(p)) { it.remove(); continue; }
			double eff = k.age * (double) base(p) / duration(p);
			float sz = p.size;
			switch (p.effect) {
				case 0 -> {
					if (eff <= 4) for (int i = 0; i < 10; i++) {
						double a = RNG.nextDouble() * Math.PI * 2, r = (0.3 + eff * 0.35) * sz;
						dust(level, k.x + Math.cos(a) * r, k.y + 0.1, k.z + Math.sin(a) * r, p.color, 0.8f);
					}
				}
				case 2 -> {
					for (int i = 0; i < 2; i++) {
						double yy = k.y + 0.2 + eff * 0.08 * sz + RNG.nextDouble() * 0.3;
						double wob = Math.sin(eff * 0.4 + i * 3) * 0.3 * sz;
						dust(level, k.x + wob + (RNG.nextDouble() - 0.5) * 0.3, yy, k.z + (RNG.nextDouble() - 0.5) * 0.3, p.color, 0.8f);
					}
				}
				case 3 -> {
					if (eff <= 14) {
						double rad = (0.3 + eff * 0.17) * sz;
						for (int i = 0; i < 22; i++) {
							double th = RNG.nextDouble() * Math.PI * 2, ph = Math.acos(2 * RNG.nextDouble() - 1);
							int col = (i % 3 == 0) ? 0xFFFFFF : p.color;
							dust(level, k.x + Math.sin(ph) * Math.cos(th) * rad, k.y + 1.0 + Math.cos(ph) * rad - eff * eff * 0.006,
									k.z + Math.sin(ph) * Math.sin(th) * rad, col, 0.7f);
						}
					}
				}
				case 4 -> {
					if (eff <= 8) {
						double rad = eff * 0.35 * sz;
						for (int i = 0; i < 18; i++) {
							double a = RNG.nextDouble() * Math.PI * 2;
							dust(level, k.x + Math.cos(a) * rad, k.y + 0.4 + RNG.nextDouble() * 0.8, k.z + Math.sin(a) * rad, p.color, 1.2f);
						}
					}
				}
				case 5 -> {
					for (int i = 0; i < 6; i++) {
						dust(level, k.x + (RNG.nextDouble() - 0.5) * 2.4 * sz, k.y + 3.0 - eff * 0.07 - RNG.nextDouble() * 0.4,
								k.z + (RNG.nextDouble() - 0.5) * 2.4 * sz, CONFETTI[RNG.nextInt(CONFETTI.length)], 0.6f);
					}
				}
				default -> { }
			}
		}
	}

	// ------------------------------------------------------------ Welt: Blitz + Explosionsring

	public static void render(WorldRenderContext ctx) {
		if (KILLS.isEmpty()) return;
		renderFixed(ctx);
		Config.KillProfile p = Config.get().kill;
		if (p.effect != 0 && p.effect != 4) return;
		Minecraft mc = Minecraft.getInstance();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 cam = ctx.worldState().cameraRenderState.pos;
		PoseStack ps = ctx.matrices();
		ps.pushPose();
		ps.translate(-cam.x, -cam.y, -cam.z);
		Matrix4f m = ps.last().pose();
		VertexConsumer vc = ctx.consumers().getBuffer(RenderTypes.debugFilledBox());
		float op = p.opacity / 100f;

		for (Kill k : KILLS) {
			if (k.fixed()) continue;
			double t = (k.age + partial) / duration(p);
			if (p.effect == 4) {
				float a = (float) (op * (1 - t));
				double e = 1 - Math.pow(1 - t, 3);
				Shockwave.band(vc, m, k.x, k.y, k.z, 3.5 * p.size * e, 0.25 * p.size, a, p.color, false);
				Shockwave.band(vc, m, k.x, k.y + 0.02, k.z, 2.0 * p.size * e, 0.15 * p.size, a, 0xFFFFFF, false);
			} else {
				float flicker = 0.8f + 0.2f * (float) Math.sin(k.age * 2.1);
				float a = (float) (op * (1 - t * t)) * flicker;
				bolt(vc, m, k, cam, p, a, k.seed + k.age / 3);
			}
		}
		ps.popPose();
	}

	/** Feste Effekte: Farbe, Größe und Dauer kommen aus KillShow, nicht aus den Einstellungen. */
	private static void renderFixed(WorldRenderContext ctx) {
		Vec3 cam = ctx.worldState().cameraRenderState.pos;
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Kill k : KILLS) {
			if (!k.fixed()) continue;
			double dx = k.x - cam.x, dy = k.y - cam.y, dz = k.z - cam.z, t = (k.age + partial) / 20.0;
			VertexConsumer vc = ctx.consumers().getBuffer(KillLayer.type());
			KillShow.draw(KillLayer.sink(vc, ctx.matrices().last(), dx, dy, dz), k.effect, t, k.seed, -dx, -dy, -dz);
		}
	}

	/** Gezackter Blitz von oben nach unten, immer zur Kamera gedreht. */
	private static void bolt(VertexConsumer vc, Matrix4f m, Kill k, Vec3 cam, Config.KillProfile p, float alpha, long seed) {
		double dx = cam.x - k.x, dz = cam.z - k.z, len = Math.max(1e-4, Math.sqrt(dx * dx + dz * dz));
		// Seitenrichtung senkrecht zur Blickrichtung (horizontal)
		double sx = -dz / len, sz = dx / len;
		Random r;
		final int n = 12;
		double top = k.y + 18, step = 18.0 / n;
		for (int pass = 0; pass < 2; pass++) {
			double w = (pass == 0 ? 0.28 : 0.09) * p.size;
			int rgb = pass == 0 ? p.color : 0xFFFFFF;
			int col = Shockwave.argb(pass == 0 ? alpha * 0.55f : alpha, rgb);
			r = new Random(seed);
			double px = k.x, pz = k.z, py = top;
			for (int i = 1; i <= n; i++) {
				double jitter = (i == n) ? 0 : 0.9;
				double nx = k.x + (r.nextDouble() - 0.5) * 2 * jitter * (1 - i / (double) n * 0.6);
				double nz = k.z + (r.nextDouble() - 0.5) * 2 * jitter * (1 - i / (double) n * 0.6);
				double ny = top - step * i;
				Shockwave.quad2(vc, m,
						(float) (px - sx * w), (float) py, (float) (pz - sz * w),
						(float) (px + sx * w), (float) py, (float) (pz + sz * w),
						(float) (nx + sx * w), (float) ny, (float) (nz + sz * w),
						(float) (nx - sx * w), (float) ny, (float) (nz - sz * w), col, col, col, col);
				px = nx; pz = nz; py = ny;
			}
		}
	}

	// ------------------------------------------------------------ Bildschirm: K.O. + Blitz-Flash

	public static void drawHud(GuiGraphics g, DeltaTracker tracker) {
		if (KILLS.isEmpty()) return;
		Config.KillProfile p = Config.get().kill;
		Minecraft mc = Minecraft.getInstance();
		int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
		for (Kill k : KILLS) {
			if (k.fixed()) continue;
			double t = (double) k.age / duration(p);
			if (p.effect == 0 && k.age >= 1 && k.age <= 3) {
				int a = (int) (70 * (p.opacity / 100.0));
				g.fill(0, 0, w, h, (a << 24) | 0xFFFFFF);
			}
			if (p.effect == 1) {
				float pop = (float) Math.min(1.0, k.age / 5.0);
				float shake = (float) (Math.sin(k.age * 2.2) * (1 - t) * 2);
				float sc = (3.2f + (1 - pop) * 2f) * p.size;
				float alpha = (float) (p.opacity / 100.0 * (1 - Math.max(0, (t - 0.65) / 0.35)));
				int ia = Math.max(4, Math.min(255, (int) (alpha * 255)));
				var font = mc.font;
				String text = "K.O.";
				g.pose().pushMatrix();
				g.pose().translate(w / 2f + shake, h * 0.28f);
				g.pose().scale(sc);
				int tw = font.width(text);
				g.drawString(font, text, -tw / 2 + 1, 1, (ia << 24) | 0x000000, false);
				g.drawString(font, text, -tw / 2, 0, (ia << 24) | (p.color & 0xFFFFFF), false);
				g.pose().popMatrix();
			}
		}
	}
}
