package xuro.mods.auction;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * XuroAuktion
 *  1) Auktions-HUD: erkennt /pay-Zahlungen ("Name hat dir $X gesendet.") als Gebote, zeigt Rangliste, Restzeit und Gewinner.
 *     /xauktion start <Minuten> [Startgebot]  |  /xauktion ende  |  /xauktion stop  |  /xauktion hud
 *  2) XuroMarket-Preise: Ø-Preis, 7 Tage, guenstigstes AH, beste Order und Shop als Tooltip an jedem Item.
 *     /xpreis (Item in der Hand)  |  /xpreis <Name>  |  /xpreis update
 */
public class XuroAuktion implements ClientModInitializer {
    // ---------- Farben (SquizyySMP: Lila und Gold) ----------
    private static final int BG = 0xE0140A24, BG2 = 0xE02A1245, GOLD = 0xFFFFC94D, PURPLE = 0xFFB46CFF, WHITE = 0xFFF4EAFF, MUTED = 0xFF9C8CB5, GREEN = 0xFF7DFF9A;

    // ---------- Auktion ----------
    private static final Pattern PAY = Pattern.compile("([A-Za-z0-9_.]{3,17}) hat dir \\$([0-9][0-9.,]*)([KMBT]?) gesendet");
    private static boolean active, showHud = true;
    private static long endAt, startedAt, doneAt;
    private static double minBid;
    private static final Map<String, Double> BIDS = new LinkedHashMap<>();
    private static String winner;
    private static double winBid;

    // ---------- XuroMarket ----------
    private static final String API = "https://xuromarket.netlify.app/api/market";
    private record Price(Double avg, Double avg7d, Double ahMin, Double orderMax, Double shopBuy, Double shopSell, String name) { }
    private static volatile Map<String, Price> prices = Map.of();
    private static volatile long pricesAt;
    private static volatile boolean loading;
    private static int tick;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) onMessage(msg.getString()); });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (active && System.currentTimeMillis() >= endAt) finish(mc);
            if (tick++ % 6000 == 0) loadPrices();
        });
        HudRenderCallback.EVENT.register((g, delta) -> renderHud(g));
        ItemTooltipCallback.EVENT.register((stack, ctx, type, lines) -> tooltip(stack, lines));
        ClientCommandRegistrationCallback.EVENT.register((d, access) -> {
            d.register(ClientCommandManager.literal("xauktion")
                    .then(ClientCommandManager.literal("start")
                            .then(ClientCommandManager.argument("minuten", IntegerArgumentType.integer(1, 240))
                                    .executes(c -> { start(IntegerArgumentType.getInteger(c, "minuten"), 0); return 1; })
                                    .then(ClientCommandManager.argument("startgebot", StringArgumentType.word())
                                            .executes(c -> { start(IntegerArgumentType.getInteger(c, "minuten"), parse(StringArgumentType.getString(c, "startgebot"))); return 1; }))))
                    .then(ClientCommandManager.literal("ende").executes(c -> { if (active) finish(Minecraft.getInstance()); else say("Keine Auktion aktiv."); return 1; }))
                    .then(ClientCommandManager.literal("stop").executes(c -> { active = false; winner = null; BIDS.clear(); say("Auktion abgebrochen."); return 1; }))
                    .then(ClientCommandManager.literal("hud").executes(c -> { showHud = !showHud; say("Auktions-HUD " + (showHud ? "an" : "aus") + "."); return 1; })));
            d.register(ClientCommandManager.literal("xpreis")
                    .executes(c -> { held(); return 1; })
                    .then(ClientCommandManager.literal("update").executes(c -> { loadPrices(); say("Preise werden aktualisiert."); return 1; }))
                    .then(ClientCommandManager.argument("name", StringArgumentType.greedyString()).executes(c -> { search(StringArgumentType.getString(c, "name")); return 1; })));
        });
        loadPrices();
    }

    // ================= Auktion =================

    private static void say(String m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("§d[XuroAuktion] §7" + m), false);
    }

    private static double parse(String in) {
        String s = in.trim().toLowerCase(Locale.ROOT).replace(",", ".").replace("$", "");
        double mult = 1;
        if (!s.isEmpty()) {
            char l = s.charAt(s.length() - 1);
            mult = switch (l) { case 'k' -> 1e3; case 'm' -> 1e6; case 'b' -> 1e9; case 't' -> 1e12; default -> 1; };
            if (mult != 1) s = s.substring(0, s.length() - 1);
        }
        try { return Double.parseDouble(s) * mult; } catch (NumberFormatException e) { return 0; }
    }

    private static void start(int minutes, double startBid) {
        BIDS.clear(); winner = null;
        active = true; startedAt = System.currentTimeMillis(); endAt = startedAt + minutes * 60_000L; minBid = startBid;
        say("Auktion gestartet: " + minutes + " Minuten" + (startBid > 0 ? ", Startgebot $" + fmt(startBid) : "") + ". Gebote kommen per /pay an dich.");
    }

    private static void onMessage(String text) {
        if (!active) return;
        Matcher m = PAY.matcher(text);
        if (!m.find()) return;
        double amount = parse(m.group(2) + m.group(3));
        if (amount <= 0 || amount < minBid) return;
        String name = m.group(1);
        Double old = BIDS.get(name);
        double prevTop = BIDS.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        BIDS.put(name, (old == null ? 0 : old) + amount);          // mehrfaches Zahlen addiert sich zum Gebot
        double now = BIDS.get(name);
        if (now > prevTop) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.3f));
            // Letzte 15 Sekunden: bei neuem Spitzengebot verlaengern (Anti-Sniping)
            if (endAt - System.currentTimeMillis() < 15_000) endAt = System.currentTimeMillis() + 15_000;
        }
    }

    private static List<Map.Entry<String, Double>> ranking() {
        List<Map.Entry<String, Double>> l = new ArrayList<>(BIDS.entrySet());
        l.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        return l;
    }

    private static void finish(Minecraft mc) {
        active = false; doneAt = System.currentTimeMillis();
        var r = ranking();
        if (r.isEmpty()) { winner = null; say("Auktion beendet. Es gab keine Gebote."); return; }
        winner = r.get(0).getKey(); winBid = r.get(0).getValue();
        say("Auktion beendet! Gewinner: §6" + winner + " §7mit §a$" + fmt(winBid));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0f));
    }

    private static void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!showHud || mc.player == null || mc.options.hideGui) return;
        boolean showWinner = !active && winner != null && System.currentTimeMillis() - doneAt < 20_000;
        if (!active && !showWinner) return;
        int w = 176, x = (g.guiWidth() - w) / 2, y = 22;
        var rank = ranking();
        int rows = Math.min(5, rank.size());
        int h = 30 + Math.max(1, rows) * 11 + 8;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, GOLD);                       // goldener Rand
        g.fill(x, y, x + w, y + h, BG);
        g.fill(x, y, x + w, y + 14, BG2);                                         // Kopfzeile
        g.fill(x, y + 14, x + w, y + 15, PURPLE);
        g.drawString(mc.font, Component.literal("SQUIZYYSMP AUKTION").withStyle(ChatFormatting.BOLD), x + 6, y + 3, GOLD);
        if (active) {
            long left = Math.max(0, endAt - System.currentTimeMillis());
            String t = fmtTime(left);
            g.drawString(mc.font, t, x + w - 6 - mc.font.width(t), y + 3, left < 15_000 ? 0xFFFF5555 : WHITE);
            float f = Math.min(1f, (float) left / Math.max(1, endAt - startedAt));
            g.fill(x + 6, y + 19, x + w - 6, y + 22, 0xFF3A1F5C);
            g.fill(x + 6, y + 19, x + 6 + (int) ((w - 12) * f), y + 22, left < 15_000 ? 0xFFFF5555 : PURPLE);
        } else {
            g.drawString(mc.font, "beendet", x + w - 6 - mc.font.width("beendet"), y + 3, MUTED);
        }
        int ly = y + 27;
        if (rank.isEmpty()) {
            g.drawString(mc.font, active ? "Noch keine Gebote" + (minBid > 0 ? " (ab $" + fmt(minBid) + ")" : "") : "Keine Gebote", x + 6, ly, MUTED);
        }
        for (int i = 0; i < rows; i++) {
            var e = rank.get(i);
            int col = i == 0 ? GOLD : WHITE;
            g.drawString(mc.font, (i + 1) + ". " + e.getKey(), x + 6, ly, col);
            String a = "$" + fmt(e.getValue());
            g.drawString(mc.font, a, x + w - 6 - mc.font.width(a), ly, i == 0 ? GREEN : MUTED);
            ly += 11;
        }
        if (showWinner) g.drawString(mc.font, Component.literal("Gewinner: " + winner).withStyle(ChatFormatting.BOLD), x + 6, y + h - 11, GOLD);
    }

    private static String fmtTime(long ms) {
        long s = ms / 1000;
        return (s / 60) + ":" + String.format("%02d", s % 60);
    }

    // ================= XuroMarket =================

    private static void loadPrices() {
        if (loading) return;
        loading = true;
        HttpRequest rq = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(8)).header("accept", "application/json").GET().build();
        HTTP.sendAsync(rq, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
            try {
                if (err != null || res.statusCode() != 200) return;
                JsonObject root = JsonParser.parseString(res.body()).getAsJsonObject();
                if (!root.has("prices")) return;
                Map<String, Price> map = new LinkedHashMap<>();
                for (JsonElement el : root.getAsJsonArray("prices")) {
                    JsonObject o = el.getAsJsonObject();
                    map.put(o.get("item").getAsString(), new Price(num(o, "avg"), num(o, "avg7d"), num(o, "ahMin"), num(o, "orderMax"),
                            num(o, "shopBuy"), num(o, "shopSell"), o.has("name") ? o.get("name").getAsString() : o.get("item").getAsString()));
                }
                prices = map; pricesAt = System.currentTimeMillis();
            } catch (Exception ignored) {
            } finally { loading = false; }
        });
    }

    private static Double num(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? null : e.getAsDouble();
    }

    private static String fmt(double v) {
        if (v < 1000) { String s = String.format(Locale.US, "%.2f", v); if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", ""); return s.replace('.', ','); }
        String[] suf = {"", "K", "M", "B", "T"};
        int i = 0; double d = v;
        while (d >= 1000 && i < suf.length - 1) { d /= 1000; i++; }
        String s = String.format(Locale.US, "%.2f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.replace('.', ',') + suf[i];
    }

    private static Price priceOf(ItemStack st) {
        String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().toUpperCase(Locale.ROOT);
        return prices.get(id);
    }

    private static List<Component> summary(Price p, int count) {
        List<Component> l = new ArrayList<>();
        l.add(Component.literal("XuroMarket").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (p.avg() != null) l.add(Component.literal("Ø Preis: §a$" + fmt(p.avg()) + (count > 1 ? " §7(x" + count + ": $" + fmt(p.avg() * count) + ")" : "")).withStyle(ChatFormatting.GRAY));
        if (p.avg7d() != null) l.add(Component.literal("Ø 7 Tage: §a$" + fmt(p.avg7d())).withStyle(ChatFormatting.GRAY));
        if (p.ahMin() != null) l.add(Component.literal("Günstigstes AH: §e$" + fmt(p.ahMin())).withStyle(ChatFormatting.GRAY));
        if (p.orderMax() != null) l.add(Component.literal("Beste Order: §b$" + fmt(p.orderMax())).withStyle(ChatFormatting.GRAY));
        if (p.shopBuy() != null || p.shopSell() != null)
            l.add(Component.literal("Shop: §7kaufen §f" + (p.shopBuy() == null ? "-" : "$" + fmt(p.shopBuy())) + " §7verkaufen §f" + (p.shopSell() == null ? "-" : "$" + fmt(p.shopSell()))).withStyle(ChatFormatting.GRAY));
        return l;
    }

    private static void tooltip(ItemStack stack, List<Component> lines) {
        if (stack.isEmpty()) return;
        Price p = priceOf(stack);
        if (p == null || (p.avg() == null && p.ahMin() == null && p.orderMax() == null && p.shopBuy() == null && p.shopSell() == null)) return;
        lines.addAll(summary(p, stack.getCount()));
    }

    private static void held() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ItemStack st = mc.player.getMainHandItem();
        if (st.isEmpty()) { say("Nimm ein Item in die Hand oder nutze /xpreis <Name>."); return; }
        show(priceOf(st), st.getCount(), st.getHoverName().getString());
    }

    private static void search(String q) {
        String n = q.toLowerCase(Locale.ROOT).trim().replace(' ', '_');
        Price best = null;
        for (var e : prices.entrySet()) {
            String k = e.getKey().toLowerCase(Locale.ROOT);
            if (k.equals(n)) { best = e.getValue(); break; }
            if (best == null && (k.contains(n) || e.getValue().name().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))) best = e.getValue();
        }
        show(best, 1, q);
    }

    private static void show(Price p, int count, String label) {
        Minecraft mc = Minecraft.getInstance();
        if (prices.isEmpty()) { say("Die Preise sind noch nicht geladen. Versuch es gleich nochmal."); return; }
        if (p == null) { say("Kein Preis für \"" + label + "\" gefunden."); return; }
        mc.player.displayClientMessage(Component.literal("§d[XuroAuktion] §f" + p.name()), false);
        for (Component c : summary(p, count)) mc.player.displayClientMessage(c, false);
        long age = (System.currentTimeMillis() - pricesAt) / 60000;
        mc.player.displayClientMessage(Component.literal("§8Stand vor " + age + " Min. · xuromarket.netlify.app"), false);
    }
}
