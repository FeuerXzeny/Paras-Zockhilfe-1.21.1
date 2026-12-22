package de.paras.zockhilfe.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.paras.zockhilfe.Config;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Auto-Update: sucht in den öffentlichen Zockhilfe-Repos von FeuerXzeny die neueste Version für dieses Minecraft,
 * lädt sie herunter und tauscht sie beim Beenden gegen die alte JAR aus.
 * Es wird NUR von diesem einen GitHub-Konto geladen und nur über HTTPS.
 */
public final class Updater {
	private static final String OWNER = "FeuerXzeny";
	/** Nur JARs mit diesem Namen passen zu dieser Minecraft-Version. */
	private static final String PREFIX = "paras-zockhilfe-1.21.11-";
	private static final Pattern JAR = Pattern.compile(Pattern.quote(PREFIX) + "(\\d+(?:\\.\\d+)*)\\.jar");
	private static final String MOD_ID = "paraszockhilfe";
	private static final String AGENT = "ParasZockhilfe-Updater";
	private static final long MAX_SIZE = 50L * 1024 * 1024;

	public enum State { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, DOWNLOADING, READY, ERROR }

	/** Gefundene Datei auf GitHub. */
	record Found(String version, String url) {}

	public static volatile State state = State.IDLE;
	public static volatile String latest = "";
	public static volatile String message = "";
	/** Soll im Hauptmenü gefragt bzw. gemeldet werden? */
	public static volatile boolean showPrompt;
	private static volatile String downloadUrl;
	private static volatile Path staged;

	private Updater() {}

	public static String current() {
		return FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0");
	}

	private static Path stageDir() { return FabricLoader.getInstance().getConfigDir().resolve("paras_zockhilfe_update"); }

	/** Beim Start: Modus aus den Einstellungen beachten. manual = Knopf "Jetzt suchen". */
	public static synchronized void checkAsync(boolean manual) {
		int mode = Config.get().updateMode; // 0 = Automatisch, 1 = Fragen, 2 = Aus
		if (!manual && mode == 2) return;
		if (state == State.CHECKING || state == State.DOWNLOADING || state == State.READY) return;
		state = State.CHECKING;
		message = "Einen Moment ...";
		run("Suche", () -> {
			check();
			if (state != State.AVAILABLE || manual) return;
			if (mode == 0) download();
			showPrompt = true;
		});
	}

	/** Lädt die neue JAR herunter (im Hintergrund). */
	public static synchronized void downloadAsync() {
		if (state != State.AVAILABLE) return;
		state = State.DOWNLOADING;
		run("Download", Updater::download);
	}

	private interface Job { void run() throws Exception; }

	private static void run(String what, Job job) {
		Thread t = new Thread(() -> {
			try {
				job.run();
			} catch (IOException e) {
				message = what + ": keine Verbindung zu GitHub";
				state = State.ERROR;
			} catch (Exception e) {
				message = what + ": " + e.getMessage();
				state = State.ERROR;
			}
		}, AGENT);
		t.setDaemon(true);
		t.start();
	}

	private static HttpClient http() {
		return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
	}

	private static JsonArray api(HttpClient http, String path) throws Exception {
		HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.github.com/" + path))
				.header("Accept", "application/vnd.github+json").header("User-Agent", AGENT)
				.timeout(Duration.ofSeconds(15)).GET().build();
		HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() == 403 || res.statusCode() == 429) throw new Exception("zu oft gesucht, bitte später nochmal");
		if (res.statusCode() != 200) throw new Exception("GitHub antwortet " + res.statusCode());
		return JsonParser.parseString(res.body()).getAsJsonArray();
	}

	private static void check() throws Exception {
		HttpClient http = http();
		List<String> repos = zockhilfeRepos(api(http, "users/" + OWNER + "/repos?per_page=100"));
		if (repos.isEmpty()) throw new Exception("noch kein öffentliches Repo da");
		Found best = null;
		for (String repo : repos) best = best(api(http, "repos/" + OWNER + "/" + repo + "/releases?per_page=30"), repo, best);
		if (best == null) throw new Exception("noch keine Version veröffentlicht");
		latest = best.version();
		if (newer(latest, current())) {
			downloadUrl = best.url();
			message = "v" + latest + " ist da (du hast v" + current() + ")";
			state = State.AVAILABLE;
		} else {
			message = "Du hast die neueste Version (v" + current() + ")";
			state = State.UP_TO_DATE;
		}
	}

	/** Alle Repos mit "zockhilfe" im Namen. */
	static List<String> zockhilfeRepos(JsonArray repos) {
		List<String> out = new ArrayList<>();
		for (JsonElement e : repos) {
			String name = e.getAsJsonObject().get("name").getAsString();
			if (name.toLowerCase().contains("zockhilfe") && name.matches("[A-Za-z0-9._-]+")) out.add(name);
		}
		return out;
	}

	/** Höchste Version mit passender JAR; Entwürfe und Vorab-Versionen zählen nicht. */
	static Found best(JsonArray releases, String repo, Found best) {
		for (JsonElement r : releases) {
			JsonObject o = r.getAsJsonObject();
			if (flag(o, "draft") || flag(o, "prerelease")) continue;
			for (JsonElement a : o.getAsJsonArray("assets")) {
				JsonObject f = a.getAsJsonObject();
				Matcher m = JAR.matcher(f.get("name").getAsString());
				String url = f.get("browser_download_url").getAsString();
				if (!m.matches() || !url.startsWith("https://github.com/" + OWNER + "/" + repo + "/releases/download/")) continue;
				if (best == null || newer(m.group(1), best.version())) best = new Found(m.group(1), url);
			}
		}
		return best;
	}

	private static boolean flag(JsonObject o, String key) { return o.has(key) && o.get(key).getAsBoolean(); }

	private static void download() throws Exception {
		state = State.DOWNLOADING;
		message = "Lade v" + latest + " ...";
		Files.createDirectories(stageDir());
		Path tmp = stageDir().resolve("download.tmp");
		HttpRequest req = HttpRequest.newBuilder(URI.create(downloadUrl)).header("User-Agent", AGENT).timeout(Duration.ofSeconds(120)).GET().build();
		HttpResponse<InputStream> res = http().send(req, HttpResponse.BodyHandlers.ofInputStream());
		try (InputStream in = res.body()) {
			String host = res.uri().getHost();
			if (res.statusCode() != 200) throw new Exception("GitHub antwortet " + res.statusCode());
			if (!"https".equals(res.uri().getScheme()) || !(host.equals("github.com") || host.endsWith(".githubusercontent.com")))
				throw new Exception("fremde Download-Adresse");
			long n = 0;
			byte[] buf = new byte[65536];
			try (OutputStream out = Files.newOutputStream(tmp)) {
				for (int r; (r = in.read(buf)) > 0; ) {
					if ((n += r) > MAX_SIZE) throw new Exception("Datei ist zu groß");
					out.write(buf, 0, r);
				}
			}
		}
		verify(tmp, latest);
		Path target = stageDir().resolve(PREFIX + latest + ".jar");
		Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
		staged = target;
		message = "v" + latest + " ist nach dem Neustart drin.";
		state = State.READY;
	}

	/** Prüfen: vollständige, echte Zockhilfe-JAR in der versprochenen Version? */
	static void verify(Path jar, String version) throws Exception {
		try (ZipFile z = new ZipFile(jar.toFile())) {
			ZipEntry e = z.getEntry("fabric.mod.json");
			if (e == null) throw new Exception("keine Mod-Datei");
			JsonObject meta = JsonParser.parseString(new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
			if (!MOD_ID.equals(meta.get("id").getAsString())) throw new Exception("falsche Mod");
			if (!version.equals(meta.get("version").getAsString())) throw new Exception("falsche Version in der Datei");
		} catch (ZipException e) {
			throw new Exception("Datei ist kaputt");
		}
	}

	/** Pfad der gerade laufenden JAR. */
	private static Optional<Path> ownJar() {
		Optional<ModContainer> m = FabricLoader.getInstance().getModContainer(MOD_ID);
		if (m.isEmpty() || m.get().getOrigin().getKind() != ModOrigin.Kind.PATH) return Optional.empty();
		for (Path p : m.get().getOrigin().getPaths()) if (p.toString().endsWith(".jar") && Files.isRegularFile(p)) return Optional.of(p);
		return Optional.empty();
	}

	/** Beim Beenden: alte JAR gegen neue tauschen. */
	public static void installOnExit() {
		Path neu = staged;
		Optional<Path> old = ownJar();
		if (neu == null || !Files.isRegularFile(neu) || old.isEmpty()) return; // z. B. beim Entwickeln nichts anfassen
		try {
			swap(old.get(), neu, old.get().resolveSibling(neu.getFileName().toString()));
		} catch (Exception e) {
			System.err.println("[Paras Zockhilfe] Update konnte nicht eingesetzt werden: " + e);
		}
	}

	/**
	 * Windows: kleiner Helfer, der bis zu 60 s wartet, bis Minecraft zu ist. Die alte JAR wird erst zur Seite gelegt
	 * und kommt zurück, falls die neue nicht eingesetzt werden kann - so ist nie gar keine Zockhilfe da.
	 */
	static Process swap(Path oldJar, Path neu, Path dest) throws Exception {
		if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
			String ps = "$o='" + q(oldJar) + "';$n='" + q(neu) + "';$d='" + q(dest) + "';$b=$o+'.alt';$ok=$false;"
					+ "for($i=0;$i -lt 120;$i++){try{Move-Item -LiteralPath $o -Destination $b -Force -ErrorAction Stop;$ok=$true;break}catch{Start-Sleep -Milliseconds 500}};"
					+ "if($ok){try{Move-Item -LiteralPath $n -Destination $d -Force -ErrorAction Stop;Remove-Item -LiteralPath $b -Force}"
					+ "catch{Move-Item -LiteralPath $b -Destination $o -Force}}";
			return new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", ps).start();
		}
		Files.move(neu, dest, StandardCopyOption.REPLACE_EXISTING);
		if (!dest.equals(oldJar)) Files.deleteIfExists(oldJar);
		return null;
	}

	private static String q(Path p) { return p.toAbsolutePath().toString().replace("'", "''"); }

	/** true, wenn a neuer als b ist (1.10.0 > 1.9.2). */
	static boolean newer(String a, String b) {
		String[] x = a.split("[.+-]"), y = b.split("[.+-]");
		for (int i = 0; i < Math.max(x.length, y.length); i++) {
			int p = i < x.length ? num(x[i]) : 0, r = i < y.length ? num(y[i]) : 0;
			if (p != r) return p > r;
		}
		return false;
	}

	private static int num(String s) {
		try { return Integer.parseInt(s.replaceAll("\\D", "")); } catch (NumberFormatException e) { return 0; }
	}
}
