package me.adminforge;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.*;

import static me.adminforge.ItemRegistry.c;

/** 50 events. Every running event has its own timer, boss bar and mobs, so any mix can run at once. */
public class EventManager {

    // ================= definitions =================
    private record Def(String id, String title, Material icon, String reward, String desc) {}
    private record Swarm(String name, EntityType[] types, double hp, int every, int count, int max, int gear, boolean baby) {}
    private record BossDef(EntityType type, String name, double hp, double perPlayer, int gear) {}
    private record Eff(PotionEffectType type, int amp) {}

    private static final Map<String, Def> DEFS = new LinkedHashMap<>();
    private static final Map<String, Swarm> SWARMS = new HashMap<>();
    private static final Map<String, BossDef> BOSSES = new HashMap<>();
    private static final Map<String, List<Eff>> EFFECTS = new HashMap<>();
    private static final Set<String> NO_AGGRO = Set.of("chickens", "pinata");
    private static final Set<String> HAZARDS = Set.of("meteor", "storm", "tntrain", "arrowrain", "firestorm",
            "icestorm", "poisonfog", "earthquake", "skystrike");
    private static final Set<EntityType> GEARED = Set.of(EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED,
            EntityType.SKELETON, EntityType.STRAY, EntityType.WITHER_SKELETON, EntityType.PIGLIN,
            EntityType.PIGLIN_BRUTE, EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.ZOMBIFIED_PIGLIN);

    private static void def(String id, String title, Material icon, String reward, String desc) {
        DEFS.put(id, new Def(id, title, icon, reward, desc));
    }

    private static void swarm(String id, String name, double hp, int every, int count, int max, int gear, boolean baby, EntityType... types) {
        SWARMS.put(id, new Swarm(name, types, hp, every, count, max, gear, baby));
    }

    private static void boss(String id, EntityType t, String name, double hp, double per, int gear) {
        BOSSES.put(id, new BossDef(t, name, hp, per, gear));
    }

    static {
        def("meteor", "<red><bold>☄ METEOR SHOWER", Material.FIRE_CHARGE, "medium", "Marked rocks fall from the sky. Keep moving.");
        def("lootrain", "<gold><bold>✦ LOOT RAIN", Material.GOLD_INGOT, "none", "Modest loot falls from the sky.");
        def("gauntlet", "<dark_red><bold>⚔ THE GAUNTLET", Material.NETHERITE_SWORD, "none", "5 waves with a Warlord at the end.");
        def("titan", "<dark_purple><bold>♛ FORGE TITAN", Material.WITHER_SKELETON_SKULL, "none", "Boss: slams, lightning and minions.");
        def("storm", "<aqua><bold>⚡ THUNDERSTORM", Material.LIGHTNING_ROD, "medium", "Marked lightning strikes that really hurt.");
        def("supply", "<green><bold>⬇ SUPPLY DROPS", Material.CHEST, "none", "A guarded crate lands 10s after the announcement.");
        def("goblins", "<green><bold>TREASURE GOBLINS", Material.EMERALD, "small", "Fast baby zombies carrying emeralds.");
        def("bounty", "<red><bold>BOUNTY HUNT", Material.BOW, "none", "Hunt one armed outlaw for a big reward.");
        def("goldrush", "<gold><bold>GOLD RUSH", Material.GOLD_NUGGET, "none", "Gold nuggets rain down.");
        def("frenzy", "<aqua><bold>MINING FRENZY", Material.DIAMOND_PICKAXE, "none", "Haste II for everyone.");
        def("lowgrav", "<white><bold>LOW GRAVITY", Material.FEATHER, "none", "Jump high, fall slow.");
        def("sugar", "<light_purple><bold>SUGAR RUSH", Material.SUGAR, "none", "Speed II for everyone.");
        def("xpstorm", "<yellow><bold>XP STORM", Material.EXPERIENCE_BOTTLE, "none", "Free XP every few seconds.");
        def("chickens", "<yellow><bold>CHICKEN FRENZY", Material.EGG, "small", "Chickens everywhere, some with jockeys.");
        def("nether", "<red><bold>NETHER BREACH", Material.BLAZE_POWDER, "small", "Blazes pour out of a rift.");
        def("undead", "<dark_green><bold>UNDEAD NIGHT", Material.ZOMBIE_HEAD, "small", "Armored undead hunt you down.");
        def("skeletons", "<white><bold>BONE RAID", Material.BONE, "small", "Armored skeleton archers.");
        def("spiders", "<dark_red><bold>SPIDER SWARM", Material.SPIDER_EYE, "small", "Fast venomous spiders.");
        def("creepers", "<green><bold>CREEPER FEST", Material.CREEPER_HEAD, "small", "Creepers, some charged. No block damage.");
        def("witches", "<dark_purple><bold>WITCH COVEN", Material.CAULDRON, "small", "Witches throwing nasty potions.");
        def("raiders", "<gold><bold>PILLAGER RAID", Material.CROSSBOW, "small", "Pillagers and vindicators.");
        def("phantoms", "<blue><bold>PHANTOM NIGHT", Material.PHANTOM_MEMBRANE, "small", "Big phantoms dive from above.");
        def("drowned", "<aqua><bold>DROWNED TIDE", Material.TRIDENT, "small", "Drowned with tridents.");
        def("piglins", "<gold><bold>BRUTE SQUAD", Material.GOLDEN_AXE, "small", "Piglin brutes with axes.");
        def("endermen", "<light_purple><bold>RIFT WALKERS", Material.ENDER_PEARL, "small", "Aggressive endermen.");
        def("magma", "<red><bold>MAGMA TIDE", Material.MAGMA_CREAM, "small", "Big molten cubes.");
        def("vexes", "<aqua><bold>VEX HAUNTING", Material.IRON_SWORD, "small", "Vexes fly through walls.");
        def("stampede", "<dark_red><bold>RAVAGER STAMPEDE", Material.SADDLE, "small", "Ravagers charge at you.");
        def("wolves", "<gray><bold>DIRE WOLVES", Material.LEAD, "small", "Angry wolf packs.");
        def("zoglins", "<red><bold>ZOGLIN RAMPAGE", Material.ROTTEN_FLESH, "small", "Zoglins hit like trucks.");
        def("blazeking", "<gold><bold>★ BLAZE KING", Material.BLAZE_ROD, "none", "Boss: fireball barrages.");
        def("frostlord", "<aqua><bold>❄ FROST LORD", Material.PACKED_ICE, "none", "Boss: frost novas and slowness.");
        def("bruteking", "<gold><bold>☠ BRUTE KING", Material.NETHERITE_AXE, "none", "Boss: charges and ground slams.");
        def("witchqueen", "<dark_purple><bold>★ WITCH QUEEN", Material.SPLASH_POTION, "none", "Boss: curses and healing.");
        def("colossus", "<white><bold>★ IRON COLOSSUS", Material.IRON_BLOCK, "none", "Boss: huge ground pounds.");
        def("ravagerking", "<dark_red><bold>☠ RAVAGER KING", Material.IRON_AXE, "none", "Boss: roars and summons vexes.");
        def("tntrain", "<red><bold>TNT RAIN", Material.TNT, "medium", "Primed TNT falls on you. No block damage.");
        def("arrowrain", "<white><bold>ARROW RAIN", Material.ARROW, "medium", "Arrows rain from above.");
        def("firestorm", "<gold><bold>FIRESTORM", Material.LAVA_BUCKET, "medium", "Fireballs fall from the sky.");
        def("icestorm", "<aqua><bold>BLIZZARD", Material.SNOWBALL, "medium", "Freezing cold that hurts. Keep moving.");
        def("poisonfog", "<dark_green><bold>POISON FOG", Material.FERMENTED_SPIDER_EYE, "medium", "Wither fog. Milk helps.");
        def("earthquake", "<yellow><bold>EARTHQUAKE", Material.ANVIL, "medium", "The ground throws you into the air.");
        def("blackout", "<dark_gray><bold>BLACKOUT", Material.BLACK_CONCRETE, "small", "Darkness and shadow mobs.");
        def("skystrike", "<yellow><bold>SKYSTRIKE", Material.END_CRYSTAL, "medium", "You get marked, then a huge bolt lands.");
        def("blessing", "<green><bold>BLESSING", Material.GOLDEN_CARROT, "none", "Regen, speed and absorption for all.");
        def("lottery", "<gold><bold>LOTTERY", Material.PAPER, "none", "A random player wins a prize every 30s.");
        def("treasure", "<yellow><bold>TREASURE HUNT", Material.COMPASS, "none", "Kill the guards to unlock the loot.");
        def("hill", "<gold><bold>KING OF THE HILL", Material.GOLDEN_HELMET, "none", "Hold the zone to score. Winner gets paid.");
        def("pinata", "<light_purple><bold>LOOT PIÑATA", Material.PINK_WOOL, "none", "Chase down the piñata sheep.");
        def("bloodmoon", "<dark_red><bold>BLOOD MOON", Material.RED_DYE, "small", "Mixed armored mobs in the dark.");

        // swarms: id, name, hp, every(ticks), count per player, max alive, gear tier, baby, types...
        swarm("goblins", "<green>Treasure Goblin", 18, 200, 2, 10, 1, true, EntityType.ZOMBIE);
        swarm("nether", "<red>Breach Blaze", 26, 240, 2, 8, 0, false, EntityType.BLAZE);
        swarm("undead", "<dark_green>Undead", 24, 160, 2, 14, 1, false, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.HUSK);
        swarm("skeletons", "<white>Bone Archer", 26, 200, 2, 12, 1, false, EntityType.SKELETON, EntityType.STRAY);
        swarm("spiders", "<dark_red>Venom Spider", 22, 160, 3, 16, 0, false, EntityType.SPIDER, EntityType.CAVE_SPIDER);
        swarm("creepers", "<green>Blast Creeper", 22, 220, 2, 8, 0, false, EntityType.CREEPER);
        swarm("witches", "<dark_purple>Coven Witch", 40, 300, 1, 6, 0, false, EntityType.WITCH);
        swarm("raiders", "<gold>Raider", 36, 240, 2, 12, 2, false, EntityType.PILLAGER, EntityType.VINDICATOR);
        swarm("phantoms", "<blue>Night Terror", 30, 220, 2, 8, 0, false, EntityType.PHANTOM);
        swarm("drowned", "<aqua>Drowned Hunter", 30, 220, 2, 10, 1, false, EntityType.DROWNED);
        swarm("piglins", "<gold>Brute Guard", 50, 280, 1, 6, 2, false, EntityType.PIGLIN_BRUTE);
        swarm("endermen", "<light_purple>Rift Walker", 60, 300, 1, 5, 0, false, EntityType.ENDERMAN);
        swarm("magma", "<red>Molten Cube", 40, 220, 2, 8, 0, false, EntityType.MAGMA_CUBE);
        swarm("vexes", "<aqua>Spite Vex", 20, 200, 3, 12, 1, false, EntityType.VEX);
        swarm("stampede", "<dark_red>Stampede Beast", 90, 400, 1, 4, 0, false, EntityType.RAVAGER);
        swarm("wolves", "<gray>Dire Wolf", 28, 160, 3, 15, 0, false, EntityType.WOLF);
        swarm("zoglins", "<red>Rage Zoglin", 60, 320, 1, 5, 0, false, EntityType.ZOGLIN);
        swarm("bloodmoon", "<dark_red>Blood Spawn", 34, 120, 3, 22, 2, false, EntityType.ZOMBIE, EntityType.SKELETON,
                EntityType.SPIDER, EntityType.CREEPER, EntityType.WITCH, EntityType.PILLAGER);
        swarm("blackout", "<dark_gray>Shade", 26, 140, 3, 18, 1, false, EntityType.CAVE_SPIDER, EntityType.ZOMBIE, EntityType.SKELETON);

        // bosses: id, type, name, base hp, hp per player (up to 8), gear tier
        boss("titan", EntityType.WITHER_SKELETON, "<dark_purple><bold>♛ Forge Titan", 350, 100, 3);
        boss("blazeking", EntityType.BLAZE, "<gold><bold>★ Blaze King", 300, 90, 0);
        boss("frostlord", EntityType.STRAY, "<aqua><bold>❄ Frost Lord", 300, 90, 3);
        boss("bruteking", EntityType.PIGLIN_BRUTE, "<gold><bold>☠ Brute King", 400, 100, 3);
        boss("witchqueen", EntityType.WITCH, "<dark_purple><bold>★ Witch Queen", 280, 80, 0);
        boss("colossus", EntityType.IRON_GOLEM, "<white><bold>★ Iron Colossus", 500, 130, 0);
        boss("ravagerking", EntityType.RAVAGER, "<dark_red><bold>☠ Ravager King", 450, 110, 0);

        EFFECTS.put("frenzy", List.of(new Eff(PotionEffectType.HASTE, 1)));
        EFFECTS.put("lowgrav", List.of(new Eff(PotionEffectType.JUMP_BOOST, 2), new Eff(PotionEffectType.SLOW_FALLING, 0)));
        EFFECTS.put("sugar", List.of(new Eff(PotionEffectType.SPEED, 1)));
        EFFECTS.put("blessing", List.of(new Eff(PotionEffectType.REGENERATION, 1), new Eff(PotionEffectType.SPEED, 0),
                new Eff(PotionEffectType.ABSORPTION, 1)));
        EFFECTS.put("blackout", List.of(new Eff(PotionEffectType.DARKNESS, 0)));
        EFFECTS.put("bloodmoon", List.of(new Eff(PotionEffectType.DARKNESS, 0)));
    }

    public static final List<String> EVENT_IDS = List.copyOf(DEFS.keySet());

    public static String title(String id) { return DEFS.containsKey(id) ? DEFS.get(id).title() : "<green>" + id; }
    public static Material icon(String id) { return DEFS.get(id).icon(); }
    public static String desc(String id) { return DEFS.get(id).desc(); }

    public static String category(String id) {
        if (BOSSES.containsKey(id) || id.equals("gauntlet") || id.equals("bounty")) return "<dark_red>Danger: boss fight";
        if (HAZARDS.contains(id)) return "<red>Danger: hazard";
        if (SWARMS.containsKey(id) || id.equals("chickens")) return "<gold>Danger: mob swarm";
        return "<green>Utility / bonus";
    }

    // ================= state =================
    private static class Running {
        String id;
        BukkitTask task;
        BossBar bar;
        int ticks, total, wave, rest;
        Player center;
        LivingEntity boss;
        Location spot;
        final Set<UUID> mobs = new HashSet<>();
        final Set<UUID> guards = new HashSet<>();
        final Set<UUID> dead = new HashSet<>();
        final Map<UUID, Integer> pts = new HashMap<>();
        final List<Location> marks = new ArrayList<>();
    }

    private final AdminForge plugin;
    private final Random rng = new Random();
    private final NamespacedKey eventKey;
    private final Map<String, Running> running = new LinkedHashMap<>();
    private final Map<UUID, Long> temps = new LinkedHashMap<>();
    private boolean lagging;
    private double lastTps = 20;
    private int sec, autoLeft = -1;
    private List<Player> fighterCache = List.of();
    private long fighterAt;

    public EventManager(AdminForge plugin) {
        this.plugin = plugin;
        this.eventKey = new NamespacedKey(plugin, "forge_event");
        Bukkit.getScheduler().runTaskTimer(plugin, this::housekeeping, 20L, 20L);
    }

    private double d(String path, double def) { return plugin.getConfig().getDouble(path, def); }

    public boolean isRunning(String id) { return running.containsKey(id); }
    public Set<String> runningIds() { return running.keySet(); }
    public boolean isLagging() { return lagging; }
    public double tps() { return lastTps; }
    public int tempCount() { return temps.size(); }

    public boolean isEventEntity(Entity e) {
        return e.getPersistentDataContainer().has(eventKey, PersistentDataType.BYTE);
    }

    private void tag(Entity e) { e.getPersistentDataContainer().set(eventKey, PersistentDataType.BYTE, (byte) 1); }

    private void temp(Entity en, int seconds) {
        tag(en);
        temps.put(en.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
    }

    public int liveMobs() {
        int n = 0;
        for (Running r : running.values()) n += r.mobs.size();
        return n;
    }

    private int cap() { return (int) d("lag.max-event-mobs", 180); }

    // ================= start / stop =================
    public boolean start(String id, int seconds) {
        if (!DEFS.containsKey(id) || running.containsKey(id)) return false;
        List<Player> targets = fighters();
        if ((id.equals("gauntlet") || BOSSES.containsKey(id)) && targets.isEmpty()) {
            Bukkit.broadcast(c("<red>That event needs a survival player to fight."));
            return true;
        }
        Running r = new Running();
        r.id = id;
        int secs = id.equals("gauntlet") ? Math.max(600, seconds) : BOSSES.containsKey(id) ? Math.max(300, seconds) : seconds;
        r.total = secs * 20;
        BarColor color = BOSSES.containsKey(id) ? BarColor.PURPLE
                : (SWARMS.containsKey(id) || HAZARDS.contains(id) || id.equals("gauntlet") || id.equals("bounty")) ? BarColor.RED
                : BarColor.GREEN;
        String bt = LegacyComponentSerializer.legacySection().serialize(c(title(id)));
        r.bar = Bukkit.createBossBar(bt, color, BarStyle.SEGMENTED_10);
        for (Player p : Bukkit.getOnlinePlayers()) {
            r.bar.addPlayer(p);
            p.showTitle(net.kyori.adventure.title.Title.title(c(title(id)), c("<gray>Lasts " + r.total / 20 + "s")));
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1f);
        }
        Bukkit.broadcast(c(title(id) + " <gray>has started for <yellow>" + r.total / 20 + "s<gray>! " + desc(id)));
        running.put(id, r);
        if (id.equals("gauntlet")) r.center = targets.get(rng.nextInt(targets.size()));
        if (BOSSES.containsKey(id)) spawnBoss(r, targets.get(rng.nextInt(targets.size())));
        if (running.containsKey(id)) r.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(r), 10L, 10L);
        return true;
    }

    public boolean stop(String id, boolean announce) {
        Running r = running.remove(id);
        if (r == null) return false;
        if (r.task != null) r.task.cancel();
        r.bar.removeAll();
        for (UUID u : r.mobs) {
            Entity en = Bukkit.getEntity(u);
            if (en != null) en.remove();
        }
        if (announce) Bukkit.broadcast(c(title(id) + " <green>has ended!"));
        return true;
    }

    public void stopAll(boolean announce) {
        for (String id : new ArrayList<>(running.keySet())) stop(id, announce);
    }

    public void addViewer(Player p) {
        for (Running r : running.values()) r.bar.addPlayer(p);
    }

    public void onPlayerDeath(Player p) {
        for (Running r : running.values()) r.dead.add(p.getUniqueId());
    }

    /** Starts up to count random events from the whole list (skips ones already running). */
    public List<String> startRandom(int count, int seconds) {
        return startFrom(EVENT_IDS, count, seconds);
    }

    private List<String> startFrom(List<String> source, int count, int seconds) {
        List<String> pool = new ArrayList<>(source);
        pool.removeIf(running::containsKey);
        pool.removeIf(id -> !DEFS.containsKey(id));
        if (fighters().isEmpty()) pool.removeIf(id -> id.equals("gauntlet") || BOSSES.containsKey(id));
        Collections.shuffle(pool, rng);
        List<String> started = new ArrayList<>();
        for (String id : pool) {
            if (started.size() >= count) break;
            if (start(id, seconds) && running.containsKey(id)) started.add(id);
        }
        return started;
    }

    /** Removes every event mob and tracked item. Events keep running. */
    public int clearAll() {
        int n = 0;
        for (Running r : running.values()) {
            for (UUID u : new ArrayList<>(r.mobs)) {
                Entity e = Bukkit.getEntity(u);
                if (e != null) { e.remove(); n++; }
            }
            r.mobs.clear();
            r.guards.clear();
        }
        for (UUID u : new ArrayList<>(temps.keySet())) {
            Entity e = Bukkit.getEntity(u);
            if (e != null) { e.remove(); n++; }
        }
        temps.clear();
        return n;
    }

    /** Removes leftover tagged entities (e.g. after a crash) when chunks load. */
    public void sweep(List<Entity> entities) {
        for (Entity en : entities) {
            if (!isEventEntity(en) || tracked(en.getUniqueId())) continue;
            Bukkit.getScheduler().runTask(plugin, () -> { if (en.isValid()) en.remove(); });
        }
    }

    private boolean tracked(UUID u) {
        if (temps.containsKey(u)) return true;
        for (Running r : running.values()) if (r.mobs.contains(u)) return true;
        return false;
    }

    // ================= lag guard / housekeeping =================
    private void housekeeping() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Long>> it = temps.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> en = it.next();
            Entity ent = Bukkit.getEntity(en.getKey());
            if (ent == null || !ent.isValid()) { it.remove(); continue; }
            if (now >= en.getValue()) { ent.remove(); it.remove(); }
        }
        sec++;
        for (Running r : running.values()) {
            if (r.id.equals("gauntlet") || BOSSES.containsKey(r.id)) continue;
            r.mobs.removeIf(u -> { Entity e = Bukkit.getEntity(u); return e == null || !e.isValid(); });
        }
        if (sec % 5 == 0) { lagCheck(); cullFar(); }
        autoTick();
    }

    private void lagCheck() {
        double[] t;
        try { t = Bukkit.getTPS(); } catch (Throwable ex) { return; }
        lastTps = Math.min(20.0, t[0]);
        double pause = d("lag.pause-below-tps", 12), emergency = d("lag.emergency-tps", 10);
        boolean was = lagging;
        lagging = lastTps < pause || (was && lastTps < pause + 2);
        if (lagging && !was) notifyAdmins("<red>[AdminForge] TPS " + String.format("%.1f", lastTps) + ": event spawns paused to protect the server.");
        if (!lagging && was) notifyAdmins("<green>[AdminForge] TPS recovered: event spawns resumed.");
        if (lastTps < emergency) trimMobs(cap() / 2);
    }

    private void notifyAdmins(String msg) {
        for (Player p : Bukkit.getOnlinePlayers()) if (p.hasPermission("adminforge.admin")) p.sendMessage(c(msg));
    }

    private void trimMobs(int limit) {
        int excess = liveMobs() - limit;
        for (Running r : running.values()) {
            if (r.id.equals("gauntlet")) continue;
            for (UUID u : new ArrayList<>(r.mobs)) {
                if (excess <= 0) return;
                if (r.boss != null && r.boss.getUniqueId().equals(u)) continue;
                Entity e = Bukkit.getEntity(u);
                if (e != null) e.remove();
                r.mobs.remove(u);
                excess--;
            }
        }
    }

    /** Mobs stranded far from every player are removed. */
    private void cullFar() {
        List<Player> ps = fighters();
        for (Running r : running.values()) {
            if (r.id.equals("gauntlet")) continue;
            for (UUID u : new ArrayList<>(r.mobs)) {
                if (r.boss != null && r.boss.getUniqueId().equals(u)) continue;
                Entity e = Bukkit.getEntity(u);
                if (e == null) continue;
                boolean near = false;
                for (Player p : ps) {
                    if (p.getWorld() == e.getWorld() && p.getLocation().distanceSquared(e.getLocation()) < 96 * 96) { near = true; break; }
                }
                if (!near) { e.remove(); r.mobs.remove(u); }
            }
        }
    }

    private void autoTick() {
        if (!plugin.getConfig().getBoolean("auto-events.enabled", false)) { autoLeft = -1; return; }
        if (autoLeft < 0) autoLeft = (int) d("auto-events.interval-minutes", 30) * 60;
        if (Bukkit.getOnlinePlayers().isEmpty()) return;
        if (--autoLeft > 0) return;
        autoLeft = (int) d("auto-events.interval-minutes", 30) * 60;
        if (lagging) return;
        List<String> pool = plugin.getConfig().getStringList("auto-events.pool");
        if (pool.isEmpty()) pool = EVENT_IDS;
        startFrom(pool, 1, (int) d("auto-events.duration-seconds", 180));
    }

    // ================= helpers =================
    private List<Player> fighters() {
        long now = System.currentTimeMillis();
        if (now - fighterAt < 400) return fighterCache;
        List<Player> out = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.isDead() && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE)) out.add(p);
        }
        fighterCache = out;
        fighterAt = now;
        return out;
    }

    private List<Player> playersNear(Location at, double radius) {
        List<Player> out = new ArrayList<>();
        for (Player p : fighters()) {
            if (p.getWorld() == at.getWorld() && p.getLocation().distanceSquared(at) <= radius * radius) out.add(p);
        }
        return out;
    }

    private Location near(Player p, int radius) {
        World w = p.getWorld();
        int x = p.getLocation().getBlockX() + rng.nextInt(radius * 2 + 1) - radius;
        int z = p.getLocation().getBlockZ() + rng.nextInt(radius * 2 + 1) - radius;
        int y = w.getEnvironment() == World.Environment.NORMAL ? w.getHighestBlockYAt(x, z) + 1 : p.getLocation().getBlockY();
        return new Location(w, x + 0.5, y, z + 0.5);
    }

    /** Same height as the player, so hazards still reach people hiding underground. */
    private Location around(Player p, int radius) {
        Location l = p.getLocation();
        return new Location(l.getWorld(), l.getX() + rng.nextInt(radius * 2 + 1) - radius, l.getY(), l.getZ() + rng.nextInt(radius * 2 + 1) - radius);
    }

    /** A free standing spot 5..radius blocks from the player at about their height. */
    private Location spot(Player p, int radius) { return spotAt(p.getLocation(), radius); }

    private Location spotAt(Location center, int radius) {
        World w = center.getWorld();
        for (int t = 0; t < 8; t++) {
            double ang = rng.nextDouble() * Math.PI * 2;
            double dist = 5 + rng.nextDouble() * Math.max(1, radius - 5);
            int x = (int) Math.floor(center.getX() + Math.cos(ang) * dist);
            int z = (int) Math.floor(center.getZ() + Math.sin(ang) * dist);
            int py = center.getBlockY();
            for (int dy = 4; dy >= -6; dy--) {
                int y = py + dy;
                if (y < w.getMinHeight() + 1 || y >= w.getMaxHeight() - 2) continue;
                if (w.getBlockAt(x, y, z).isPassable() && !w.getBlockAt(x, y, z).isLiquid()
                        && w.getBlockAt(x, y + 1, z).isPassable() && !w.getBlockAt(x, y - 1, z).isPassable()) {
                    return new Location(w, x + 0.5, y, z + 0.5);
                }
            }
        }
        return center.clone().add(rng.nextInt(7) - 3, 0, rng.nextInt(7) - 3);
    }

    /** How many free blocks there are above the location (up to max). */
    private int skyY(Location l, int max) {
        World w = l.getWorld();
        int x = l.getBlockX(), z = l.getBlockZ(), y = l.getBlockY();
        for (int h = 2; h <= max; h++) {
            if (y + h >= w.getMaxHeight() || !w.getBlockAt(x, y + h, z).isPassable()) return Math.max(2, h - 1);
        }
        return max;
    }

    private void ring(Location c, double radius, Particle pt) {
        World w = c.getWorld();
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            w.spawnParticle(pt, c.getX() + Math.cos(a) * radius, c.getY() + 0.2, c.getZ() + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    private void give(Player p, ItemStack is) {
        if (is == null) return;
        p.getInventory().addItem(is).values().forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
    }

    private void giveAll(Player p, List<ItemStack> items) { for (ItemStack is : items) give(p, is); }

    private Item dropItem(World w, Location l, ItemStack is) {
        Item it = w.dropItem(l, is);
        temp(it, (int) d("lag.item-despawn-seconds", 90));
        return it;
    }

    private ItemStack randomCustom() {
        // 95% themed items, 5% anything (including the admin originals)
        List<String> ids = rng.nextDouble() < 0.95 ? plugin.items().themed : new ArrayList<>(plugin.items().ids());
        return plugin.items().build(ids.get(rng.nextInt(ids.size())), 1);
    }

    // ---------- damage ----------
    public void hurt(Player p, double dmg, double truePart) {
        if (p == null || p.isDead()) return;
        if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) return;
        dmg *= d("events.damage-mult", 1.0);
        double normal = dmg * (1 - truePart);
        double extra = dmg * truePart;
        if (normal > 0) p.damage(normal);
        if (extra > 0 && !p.isDead()) trueHurt(p, extra);
    }

    /** Damage that ignores armor and resistance. Totems still work. */
    public void trueHurt(Player p, double amt) {
        if (p == null || p.isDead() || amt <= 0) return;
        if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) return;
        double abs = p.getAbsorptionAmount();
        if (abs > 0) {
            double take = Math.min(abs, amt);
            p.setAbsorptionAmount(abs - take);
            amt -= take;
        }
        if (amt <= 0) return;
        double nh = p.getHealth() - amt;
        if (nh <= 0.5) p.damage(10000);
        else p.setHealth(nh);
    }

    private double lightningDmg() { return d("events.lightning-damage", 16); }

    /** A real lightning strike: visible bolt plus damage and fire to players in the radius. */
    private void strike(Location l, double radius, double dmg) {
        World w = l.getWorld();
        w.strikeLightningEffect(l);
        w.spawnParticle(Particle.ELECTRIC_SPARK, l, 30, radius / 2, 0.5, radius / 2, 0.1);
        double t = d("events.true-damage-fraction", 0.4);
        for (Player p : playersNear(l, radius)) {
            hurt(p, dmg, t);
            p.setFireTicks(Math.max(p.getFireTicks(), 120));
        }
    }

    private void aoe(Location c, double radius, double dmg, double truePart, double launch) {
        World w = c.getWorld();
        w.spawnParticle(Particle.EXPLOSION, c, 3, radius / 3, 0.3, radius / 3, 0);
        w.playSound(c, Sound.BLOCK_ANVIL_LAND, 1.5f, 0.6f);
        for (Player p : playersNear(c, radius)) {
            hurt(p, dmg, truePart);
            if (launch > 0) p.setVelocity(p.getVelocity().setY(launch));
        }
    }

    // ---------- loot ----------
    /** "MATERIAL:amount[-max]", "forge:id:amount" or "custom", each with an optional "@chance%". */
    public List<ItemStack> roll(String tier) {
        List<ItemStack> out = new ArrayList<>();
        for (String s : plugin.getConfig().getStringList("rewards." + tier)) {
            try {
                double chance = 100;
                String body = s;
                int at = s.indexOf('@');
                if (at >= 0) { chance = Double.parseDouble(s.substring(at + 1).trim()); body = s.substring(0, at); }
                if (rng.nextDouble() * 100 >= chance) continue;
                String[] parts = body.trim().split(":");
                if (parts[0].equalsIgnoreCase("custom")) { out.add(randomCustom()); continue; }
                if (parts[0].equalsIgnoreCase("forge") && parts.length >= 2) {
                    ItemStack it = plugin.items().build(parts[1], parts.length > 2 ? amt(parts[2]) : 1);
                    if (it != null) out.add(it);
                    continue;
                }
                Material m = Material.matchMaterial(parts[0]);
                if (m != null) out.add(new ItemStack(m, parts.length > 1 ? amt(parts[1]) : 1));
            } catch (NumberFormatException ignored) { }
        }
        return out;
    }

    private int amt(String s) {
        if (s.contains("-")) {
            String[] r = s.split("-");
            int lo = Integer.parseInt(r[0].trim()), hi = Integer.parseInt(r[1].trim());
            return lo + rng.nextInt(Math.max(1, hi - lo + 1));
        }
        return Integer.parseInt(s.trim());
    }

    /** "MATERIAL:amount" or "forge:id:amount" (kits, lootrain) */
    public ItemStack parse(String s) {
        String[] parts = s.split(":");
        try {
            if (parts[0].equalsIgnoreCase("forge") && parts.length >= 2) {
                int amt = parts.length > 2 ? Integer.parseInt(parts[2]) : 1;
                return plugin.items().build(parts[1], amt);
            }
            int amt = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            if (plugin.items().has(parts[0])) return plugin.items().build(parts[0], amt);
            Material m = Material.matchMaterial(parts[0]);
            return m == null ? null : new ItemStack(m, amt);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // ---------- mobs ----------
    private void setAttr(LivingEntity m, Attribute a, double v) {
        AttributeInstance ai = m.getAttribute(a);
        if (ai != null) ai.setBaseValue(v);
    }

    private double base(LivingEntity m, Attribute a, double fallback) {
        AttributeInstance ai = m.getAttribute(a);
        return ai == null ? fallback : ai.getBaseValue();
    }

    private double maxHp(LivingEntity m) { return base(m, Attribute.GENERIC_MAX_HEALTH, 20); }

    /** Spawns a buffed, tagged event mob. Returns null if the mob cap is reached. */
    private LivingEntity mob(Running r, Location l, EntityType type, String name, double hp, boolean boss) {
        if (l == null || l.getWorld() == null) return null;
        if (!boss && liveMobs() >= cap()) return null;
        Entity ent;
        try { ent = l.getWorld().spawnEntity(l, type); } catch (Exception ex) { return null; }
        if (!(ent instanceof LivingEntity m)) { ent.remove(); return null; }
        if (m instanceof Slime s) s.setSize(3);
        if (m instanceof Phantom ph) ph.setSize(3);
        if (m instanceof PiglinAbstract pa) pa.setImmuneToZombification(true);
        if (m instanceof Wolf wf) wf.setAngry(true);
        if (m instanceof Creeper cr && rng.nextInt(4) == 0) cr.setPowered(true);

        m.customName(c(name));
        m.setCustomNameVisible(true);
        m.setGlowing(true);

        double scale = 1 + 0.1 * Math.min(Math.max(0, fighters().size() - 1), 6);
        double total = Math.min(1000, boss ? hp : hp * d("mobs.health-mult", 1.6) * scale);
        setAttr(m, Attribute.GENERIC_MAX_HEALTH, total);
        m.setHealth(total);
        if (!boss) {
            setAttr(m, Attribute.GENERIC_MOVEMENT_SPEED, base(m, Attribute.GENERIC_MOVEMENT_SPEED, 0.25) * (1 + d("mobs.speed-bonus", 0.12)));
        }
        setAttr(m, Attribute.GENERIC_FOLLOW_RANGE, d("mobs.follow-range", 48));
        AttributeInstance ar = m.getAttribute(Attribute.GENERIC_ARMOR);
        if (ar != null) ar.setBaseValue(ar.getBaseValue() + d("mobs.armor", 6));
        m.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, -1, 0));
        if (boss) m.setRemoveWhenFarAway(false);
        tag(m);
        r.mobs.add(m.getUniqueId());
        return m;
    }

    private LivingEntity spawnGeared(Running r, Location l, EntityType type, String name, double hp, int gear, boolean boss) {
        LivingEntity m = mob(r, l, type, name, hp, boss);
        if (m != null) gear(m, gear);
        return m;
    }

    private ItemStack ench(Material mat, int prot) {
        ItemStack is = new ItemStack(mat);
        is.addUnsafeEnchantment(Enchantment.PROTECTION, prot);
        return is;
    }

    private void gear(LivingEntity m, int tier) {
        if (tier <= 0 || !plugin.getConfig().getBoolean("mobs.gear", true) || !GEARED.contains(m.getType())) return;
        EntityEquipment q = m.getEquipment();
        if (q == null) return;
        Material[] set = switch (tier) {
            case 1 -> new Material[]{Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS};
            case 2 -> new Material[]{Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS};
            default -> new Material[]{Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS};
        };
        int prot = tier + 1;
        q.setHelmet(ench(set[0], prot));
        q.setChestplate(ench(set[1], prot));
        q.setLeggings(ench(set[2], prot));
        q.setBoots(ench(set[3], prot));
        Material weapon = switch (m.getType()) {
            case SKELETON, STRAY -> Material.BOW;
            case PILLAGER -> Material.CROSSBOW;
            case DROWNED -> Material.TRIDENT;
            case VINDICATOR -> tier >= 3 ? Material.NETHERITE_AXE : tier == 2 ? Material.DIAMOND_AXE : Material.IRON_AXE;
            case PIGLIN_BRUTE -> Material.GOLDEN_AXE;
            default -> tier >= 3 ? Material.NETHERITE_SWORD : tier == 2 ? Material.DIAMOND_SWORD : Material.IRON_SWORD;
        };
        q.setItemInMainHand(new ItemStack(weapon));
        q.setHelmetDropChance(0f);
        q.setChestplateDropChance(0f);
        q.setLeggingsDropChance(0f);
        q.setBootsDropChance(0f);
        q.setItemInMainHandDropChance(0f);
    }

    private void aggro(Running r) {
        if (NO_AGGRO.contains(r.id)) return;
        List<Player> ps = fighters();
        if (ps.isEmpty()) return;
        for (UUID u : r.mobs) {
            Entity e = Bukkit.getEntity(u);
            if (!(e instanceof Mob mb) || !mb.isValid()) continue;
            LivingEntity tg = mb.getTarget();
            if (tg != null && tg.isValid() && !tg.isDead()) continue;
            Player best = null;
            double bd = 48 * 48;
            for (Player p : ps) {
                if (p.getWorld() != mb.getWorld()) continue;
                double dist = p.getLocation().distanceSquared(mb.getLocation());
                if (dist < bd) { bd = dist; best = p; }
            }
            if (best != null) mb.setTarget(best);
        }
    }

    private void buff(PotionEffectType type, int level) {
        for (Player p : Bukkit.getOnlinePlayers()) p.addPotionEffect(new PotionEffect(type, 60, level, true, false, true));
    }

    // ================= main tick =================
    private void tick(Running r) {
        r.ticks += 10;
        r.bar.setProgress(Math.max(0, Math.min(1, 1.0 - (double) r.ticks / r.total)));
        if (r.ticks % 40 == 0) aggro(r);
        switch (r.id) {
            case "meteor" -> meteor(r);
            case "lootrain" -> { if (r.ticks % 80 == 0) lootRain(); }
            case "gauntlet" -> gauntlet(r);
            case "storm" -> storm(r);
            case "supply" -> supply(r);
            case "bounty" -> { if (r.ticks == 20) bounty(r); }
            case "goldrush" -> { if (r.ticks % 100 == 0) rain(Material.GOLD_NUGGET, 4); }
            case "xpstorm" -> { if (r.ticks % 100 == 0) for (Player p : Bukkit.getOnlinePlayers()) p.giveExp(12); }
            case "chickens" -> chickens(r);
            case "tntrain" -> tntrain(r);
            case "arrowrain" -> arrowrain(r);
            case "firestorm" -> firestorm(r);
            case "icestorm" -> icestorm(r);
            case "poisonfog" -> poisonfog(r);
            case "earthquake" -> earthquake(r);
            case "skystrike" -> skystrike(r);
            case "lottery" -> lottery(r);
            case "treasure" -> treasure(r);
            case "hill" -> hill(r);
            case "pinata" -> pinata(r);
            default -> { }
        }
        Swarm sw = SWARMS.get(r.id);
        if (sw != null) swarm(r, sw);
        if (BOSSES.containsKey(r.id)) bossSkills(r, r.id);
        List<Eff> effs = EFFECTS.get(r.id);
        if (effs != null) for (Eff e : effs) buff(e.type(), e.amp());
        if (running.get(r.id) == r && r.ticks >= r.total) finish(r);
    }

    /** Ran out the timer: pay the survivors, then clean up. */
    private void finish(Running r) {
        Def df = DEFS.get(r.id);
        if (!df.reward().equals("none") && r.total >= 1200) {
            for (Player p : fighters()) {
                if (r.dead.contains(p.getUniqueId())) continue;
                giveAll(p, roll(df.reward()));
                p.sendMessage(c("<green><bold>You survived! <aqua>Rewards added."));
            }
            if (!r.dead.isEmpty()) Bukkit.broadcast(c("<gray>" + r.dead.size() + " player(s) fell during " + title(r.id) + "<gray>."));
        }
        if (r.id.equals("hill") && !r.pts.isEmpty()) {
            UUID best = null;
            int bp = 0;
            for (Map.Entry<UUID, Integer> en : r.pts.entrySet()) if (en.getValue() > bp) { bp = en.getValue(); best = en.getKey(); }
            for (Map.Entry<UUID, Integer> en : r.pts.entrySet()) {
                Player p = Bukkit.getPlayer(en.getKey());
                if (p != null) giveAll(p, roll(en.getKey().equals(best) ? "big" : "small"));
            }
            Player w = best == null ? null : Bukkit.getPlayer(best);
            if (w != null) Bukkit.broadcast(c("<gold><bold>" + w.getName() + " <yellow>was king of the hill with " + bp + " points!"));
        }
        if (BOSSES.containsKey(r.id)) Bukkit.broadcast(c("<red>The boss escaped..."));
        if (r.id.equals("gauntlet")) Bukkit.broadcast(c("<red>The Gauntlet ran out of time..."));
        if (r.id.equals("treasure")) Bukkit.broadcast(c("<red>The treasure was lost."));
        stop(r.id, true);
    }

    // ================= hazards =================
    private void meteor(Running r) {
        if (r.ticks % 20 != 0) return;
        for (Location l : r.marks) {
            Location sky = l.clone().add(0, skyY(l, 26), 0);
            LargeFireball fb = l.getWorld().spawn(sky, LargeFireball.class, f -> {
                f.setDirection(new Vector(0, -1, 0));
                f.setYield(3f);
                f.setIsIncendiary(false);
                tag(f);
            });
            temp(fb, 20);
        }
        r.marks.clear();
        List<Player> ps = fighters();
        for (Player p : ps) {
            int n = ps.size() <= 2 ? 2 : 1;
            for (int i = 0; i < n; i++) {
                Location l = rng.nextInt(3) == 0 ? p.getLocation() : around(p, 10);
                ring(l, 2.5, Particle.FLAME);
                r.marks.add(l);
            }
        }
    }

    private void storm(Running r) {
        if (r.ticks % 40 == 20) {
            for (Location l : r.marks) strike(l, 3.2, lightningDmg());
            r.marks.clear();
        }
        for (Location l : r.marks) ring(l, 3.2, Particle.ELECTRIC_SPARK);
        if (r.ticks % 40 == 0) {
            for (Player p : fighters()) {
                for (int i = 0; i < 3; i++) {
                    Location l = i == 0 && rng.nextBoolean() ? p.getLocation() : around(p, 9);
                    ring(l, 3.2, Particle.ELECTRIC_SPARK);
                    r.marks.add(l);
                }
            }
        }
    }

    private void tntrain(Running r) {
        if (r.ticks % 40 != 0 || lagging) return;
        for (Player p : fighters()) {
            Location base = p.getLocation();
            Location l = base.clone().add(rng.nextInt(5) - 2, skyY(base, 12), rng.nextInt(5) - 2);
            TNTPrimed t = l.getWorld().spawn(l, TNTPrimed.class, x -> {
                x.setFuseTicks(50);
                x.setYield(2.4f);
                x.setIsIncendiary(false);
                tag(x);
            });
            temp(t, 10);
        }
    }

    private void arrowrain(Running r) {
        if (r.ticks % 20 != 0 || lagging) return;
        for (Player p : fighters()) {
            Location base = p.getLocation();
            int h = skyY(base, 14);
            for (int i = 0; i < 4; i++) {
                Location l = base.clone().add(rng.nextInt(7) - 3, h, rng.nextInt(7) - 3);
                Arrow a = l.getWorld().spawn(l, Arrow.class, x -> {
                    x.setVelocity(new Vector(0, -2.4, 0));
                    x.setDamage(5);
                    x.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                    tag(x);
                });
                temp(a, 8);
            }
        }
    }

    private void firestorm(Running r) {
        if (r.ticks % 30 != 0 || lagging) return;
        for (Player p : fighters()) {
            Location base = p.getLocation();
            int h = skyY(base, 14);
            for (int i = 0; i < 2; i++) {
                Location l = base.clone().add(rng.nextInt(9) - 4, h, rng.nextInt(9) - 4);
                SmallFireball f = l.getWorld().spawn(l, SmallFireball.class, x -> {
                    x.setDirection(new Vector(0, -1, 0));
                    x.setIsIncendiary(false);
                    tag(x);
                });
                temp(f, 10);
            }
        }
    }

    private void icestorm(Running r) {
        if (r.ticks % 20 != 0) return;
        for (Player p : fighters()) {
            p.setFreezeTicks(Math.min(p.getMaxFreezeTicks() + 20, p.getFreezeTicks() + 50));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, true, false, true));
            p.getWorld().spawnParticle(Particle.SNOWFLAKE, p.getLocation().add(0, 1, 0), 12, 1.5, 1, 1.5, 0.02);
            if (r.ticks % 40 == 0 && p.getFreezeTicks() >= p.getMaxFreezeTicks()) hurt(p, 2.5, 1.0);
        }
    }

    private void poisonfog(Running r) {
        if (r.ticks % 20 != 0) return;
        for (Player p : fighters()) {
            p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, 1, 0), 15, 2, 1, 2, 0.01);
            if (r.ticks % 40 == 0) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 50, 0));
                p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 80, 0));
            }
        }
    }

    private void earthquake(Running r) {
        if (r.ticks % 60 != 0) return;
        boolean big = r.ticks % 200 == 0;
        for (Player p : fighters()) {
            p.setVelocity(p.getVelocity().setY(big ? 1.0 : 0.6));
            p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 60, 0, true, false, true));
            p.getWorld().spawnParticle(Particle.EXPLOSION, p.getLocation(), 3, 1.5, 0.2, 1.5, 0);
            p.getWorld().playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 0.5f);
            hurt(p, big ? 7 : 3, big ? 0.4 : 0);
        }
    }

    private void skystrike(Running r) {
        if (r.ticks % 100 == 40) {
            for (Location l : r.marks) strike(l, 4, lightningDmg() * 1.4);
            r.marks.clear();
        }
        for (Location l : r.marks) ring(l, 4, Particle.ELECTRIC_SPARK);
        if (r.ticks % 100 == 0) {
            List<Player> ps = new ArrayList<>(fighters());
            Collections.shuffle(ps, rng);
            int n = Math.max(1, ps.size() / 2);
            for (int i = 0; i < n && i < ps.size(); i++) {
                r.marks.add(ps.get(i).getLocation().clone());
                ps.get(i).sendActionBar(c("<red><bold>⚡ YOU ARE MARKED - MOVE!"));
            }
        }
    }

    // ================= swarms =================
    private void swarm(Running r, Swarm s) {
        if (lagging || (r.ticks != 20 && r.ticks % s.every() != 0)) return;
        List<Player> ps = fighters();
        int max = s.max() * Math.min(3, Math.max(1, ps.size()));
        for (Player p : ps) {
            for (int i = 0; i < s.count() && r.mobs.size() < max; i++) {
                EntityType t = s.types()[rng.nextInt(s.types().length)];
                LivingEntity m = spawnGeared(r, spot(p, 14), t, s.name(), s.hp(), s.gear(), false);
                if (m == null) return;
                m.setRemoveWhenFarAway(true);
                if (s.baby() && m instanceof Zombie z) z.setBaby(true);
            }
        }
    }

    private void chickens(Running r) {
        if (lagging || (r.ticks != 20 && r.ticks % 100 != 0)) return;
        List<Player> ps = fighters();
        int max = 20 * Math.min(2, Math.max(1, ps.size()));
        for (Player p : ps) {
            for (int i = 0; i < 4 && r.mobs.size() < max; i++) {
                LivingEntity ch = mob(r, spot(p, 14), EntityType.CHICKEN, "<yellow>Lucky Chicken", 6, false);
                if (ch == null) return;
                ch.setRemoveWhenFarAway(true);
                if (rng.nextInt(3) == 0) {
                    LivingEntity jk = spawnGeared(r, ch.getLocation(), EntityType.ZOMBIE, "<red>Chicken Jockey", 14, 1, false);
                    if (jk instanceof Zombie z) { z.setBaby(true); ch.addPassenger(z); }
                }
            }
        }
    }

    // ================= loot events =================
    private void lootRain() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (rng.nextDouble() > d("events.lootrain.drop-chance", 0.45)) continue;
            boolean rare = rng.nextDouble() < d("events.lootrain.rare-chance", 0.015);
            List<String> drops = plugin.getConfig().getStringList("events.lootrain." + (rare ? "rare-drops" : "drops"));
            if (drops.isEmpty()) continue;
            ItemStack is = parse(drops.get(rng.nextInt(drops.size())));
            if (is == null) continue;
            Location base = p.getLocation();
            Location l = base.clone().add(rng.nextInt(7) - 3, skyY(base, 8), rng.nextInt(7) - 3);
            dropItem(p.getWorld(), l, is);
            p.getWorld().spawnParticle(Particle.END_ROD, l, 6, 0.2, 0.2, 0.2, 0.02);
        }
    }

    private void rain(Material m, int amount) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Location base = p.getLocation();
            dropItem(p.getWorld(), base.clone().add(rng.nextInt(7) - 3, skyY(base, 6), rng.nextInt(7) - 3), new ItemStack(m, amount));
        }
    }

    private void supply(Running r) {
        for (Location l : r.marks) l.getWorld().spawnParticle(Particle.END_ROD, l.clone().add(0, 8, 0), 60, 0.2, 8, 0.2, 0.01);
        if (r.ticks % 400 == 20) {
            List<Player> all = new ArrayList<>(Bukkit.getOnlinePlayers());
            if (all.isEmpty()) return;
            Location l = near(all.get(rng.nextInt(all.size())), 30);
            r.marks.add(l);
            Bukkit.broadcast(c("<green><bold>Supply drop <white>in 10s at " + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ()));
        } else if ((r.ticks - 20) % 400 == 200 && !r.marks.isEmpty()) {
            Location l = r.marks.remove(0);
            World w = l.getWorld();
            w.strikeLightningEffect(l);
            for (ItemStack is : roll("medium")) dropItem(w, l, is);
            for (ItemStack is : roll("small")) dropItem(w, l, is);
            if (!lagging) {
                for (int i = 0; i < 3; i++) {
                    LivingEntity g = spawnGeared(r, spotAt(l, 8), i == 0 ? EntityType.VINDICATOR : EntityType.ZOMBIE, "<green>Crate Guard", 32, 2, false);
                    if (g != null) g.setRemoveWhenFarAway(true);
                }
            }
        }
    }

    private void bounty(Running r) {
        List<Player> players = fighters();
        if (players.isEmpty()) return;
        Location l = near(players.get(rng.nextInt(players.size())), 25);
        spawnGeared(r, l, EntityType.WITHER_SKELETON, "<red><bold>Wanted Outlaw", 90, 3, false);
        Bukkit.broadcast(c("<red>Bounty spotted at <white>" + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ()));
    }

    private void lottery(Running r) {
        if (r.ticks % 600 != 0) return;
        List<Player> ps = fighters();
        if (ps.isEmpty()) return;
        Player w = ps.get(rng.nextInt(ps.size()));
        giveAll(w, roll("medium"));
        Bukkit.broadcast(c("<gold><bold>LOTTERY: <yellow>" + w.getName() + " <gold>won a prize!"));
        w.getWorld().spawnParticle(Particle.HEART, w.getLocation().add(0, 2, 0), 12, 0.5, 0.5, 0.5);
    }

    private void treasure(Running r) {
        if (r.spot == null) {
            if (r.rest > 0) { r.rest -= 10; return; }
            List<Player> ps = fighters();
            if (ps.isEmpty() || lagging) return;
            Location l = near(ps.get(rng.nextInt(ps.size())), 40);
            r.spot = l;
            int n = 4 + Math.min(ps.size(), 4);
            EntityType[] guards = {EntityType.ZOMBIE, EntityType.SKELETON, EntityType.VINDICATOR};
            for (int i = 0; i < n; i++) {
                LivingEntity g = spawnGeared(r, spotAt(l, 7), guards[rng.nextInt(guards.length)], "<yellow>Treasure Guard", 36, 2, false);
                if (g != null) r.guards.add(g.getUniqueId());
            }
            Bukkit.broadcast(c("<yellow><bold>Treasure <white>guarded at " + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ()));
            return;
        }
        if (r.ticks % 20 == 0) r.spot.getWorld().spawnParticle(Particle.END_ROD, r.spot.clone().add(0, 8, 0), 40, 0.2, 8, 0.2, 0.01);
    }

    private void hill(Running r) {
        List<Player> ps = fighters();
        if (r.spot == null) {
            if (ps.isEmpty()) return;
            r.spot = near(ps.get(rng.nextInt(ps.size())), 15);
            Bukkit.broadcast(c("<gold><bold>Hill <white>at " + r.spot.getBlockX() + " " + r.spot.getBlockY() + " " + r.spot.getBlockZ() + " <gray>- stand inside the ring!"));
            return;
        }
        if (r.ticks % 20 == 0) ring(r.spot, 6, Particle.END_ROD);
        if (r.ticks % 100 == 0) {
            for (Player p : playersNear(r.spot, 6)) {
                int n = r.pts.merge(p.getUniqueId(), 1, Integer::sum);
                p.giveExp(8);
                p.sendActionBar(c("<gold>On the hill: <yellow>" + n + " points"));
            }
        }
        if (r.ticks % 300 == 0 && !lagging) {
            for (int i = 0; i < 3; i++) {
                LivingEntity g = spawnGeared(r, spotAt(r.spot, 12), i == 0 ? EntityType.SKELETON : EntityType.ZOMBIE, "<red>Hill Raider", 28, 1, false);
                if (g != null) g.setRemoveWhenFarAway(true);
            }
        }
    }

    private void pinata(Running r) {
        if (r.ticks != 20 && r.ticks != (r.total / 20) * 10) return;
        List<Player> ps = fighters();
        if (ps.isEmpty()) return;
        int n = Math.min(4, Math.max(1, ps.size() / 2));
        for (int i = 0; i < n; i++) {
            Player p = ps.get(rng.nextInt(ps.size()));
            LivingEntity s = mob(r, spot(p, 16), EntityType.SHEEP, "<light_purple><bold>Loot Piñata", 80, true);
            if (s == null) continue;
            if (s instanceof Sheep sh) sh.setColor(DyeColor.PINK);
            s.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, -1, 1));
            Location l = s.getLocation();
            Bukkit.broadcast(c("<light_purple>A piñata appeared at <white>" + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ()));
        }
    }

    // ================= gauntlet =================
    private static final String[] WAVES = {"Husk Horde", "Frozen Archers", "Crater Brutes", "Nether Legion", "THE WARLORD"};

    private void gauntlet(Running r) {
        List<Player> players = fighters();
        if (players.isEmpty()) return;
        if (!r.mobs.isEmpty()) {
            if (r.wave >= 5) bossSkills(r, "titan");
            if (r.ticks % 100 == 0) { // pull stragglers back into the fight
                for (UUID u : new ArrayList<>(r.mobs)) {
                    Entity en = Bukkit.getEntity(u);
                    if (en == null) continue;
                    boolean close = false;
                    for (Player p : players) {
                        if (p.getWorld() == en.getWorld() && p.getLocation().distanceSquared(en.getLocation()) < 32 * 32) close = true;
                    }
                    if (!close) en.teleport(spot(players.get(rng.nextInt(players.size())), 12));
                }
            }
            return;
        }
        if (r.rest > 0) { r.rest -= 10; return; }
        if (r.wave >= 5) { waveCleared(r, r.center.getLocation()); return; }
        if (r.center == null || !players.contains(r.center)) r.center = players.get(rng.nextInt(players.size()));
        r.wave++;
        for (Player p : players) p.showTitle(net.kyori.adventure.title.Title.title(
                c("<red><bold>WAVE " + r.wave + "/5"), c("<gold>" + WAVES[r.wave - 1])));
        int n = 4 + 2 * Math.min(players.size(), 5);
        switch (r.wave) {
            case 1 -> { for (int i = 0; i < n; i++) soldier(r, EntityType.HUSK, "<red>Gauntlet Husk", 28, 1); }
            case 2 -> { for (int i = 0; i < n; i++) soldier(r, EntityType.STRAY, "<aqua>Frozen Archer", 24, 1); }
            case 3 -> {
                for (int i = 0; i < n - 2; i++) soldier(r, EntityType.VINDICATOR, "<gold>Crater Brute", 36, 2);
                for (int i = 0; i < 1 + players.size() / 3; i++) soldier(r, EntityType.RAVAGER, "<dark_red><bold>Siege Beast", 120, 0);
            }
            case 4 -> {
                for (int i = 0; i < n / 2; i++) soldier(r, EntityType.WITHER_SKELETON, "<dark_red>Legion Knight", 46, 2);
                for (int i = 0; i < n / 2; i++) soldier(r, EntityType.BLAZE, "<yellow>Legion Flame", 28, 0);
                for (int i = 0; i < 2; i++) soldier(r, EntityType.PIGLIN_BRUTE, "<gold>Legion Brute", 60, 2);
            }
            default -> {
                r.boss = soldier(r, EntityType.WITHER_SKELETON, "<dark_red><bold>⚔ THE WARLORD", Math.min(900, 300 + 90 * players.size()), 3, true);
                if (r.boss != null) setAttr(r.boss, Attribute.GENERIC_KNOCKBACK_RESISTANCE, 1);
                for (int i = 0; i < 4; i++) soldier(r, EntityType.WITHER_SKELETON, "<red>Warlord Guard", 50, 2);
            }
        }
    }

    private LivingEntity soldier(Running r, EntityType type, String name, double hp, int gear) {
        return soldier(r, type, name, hp, gear, false);
    }

    private LivingEntity soldier(Running r, EntityType type, String name, double hp, int gear, boolean boss) {
        LivingEntity m = spawnGeared(r, spotAt(r.center.getLocation(), 12), type, name, hp, gear, boss);
        if (m != null) m.setRemoveWhenFarAway(false);
        return m;
    }

    /** Called when the last mob of a wave dies. Everyone nearby gets paid. */
    private void waveCleared(Running r, Location at) {
        boolean last = r.wave >= 5;
        for (Player p : playersNear(at, 48)) giveAll(p, roll(last ? "big" : "small"));
        if (last) {
            Bukkit.broadcast(c("<gold><bold>THE GAUNTLET HAS BEEN CONQUERED!"));
            stop(r.id, true);
        } else {
            Bukkit.broadcast(c("<green>Wave " + r.wave + " cleared! <gray>Next wave in 8s."));
            r.rest = 160;
        }
    }

    // ================= bosses =================
    private void spawnBoss(Running r, Player p) {
        BossDef bd = BOSSES.get(r.id);
        int n = Math.min(8, Math.max(1, fighters().size()));
        double hp = bd.hp() + bd.perPlayer() * n;
        r.boss = spawnGeared(r, spot(p, 10), bd.type(), bd.name(), hp, bd.gear(), true);
        if (r.boss == null) {
            Bukkit.broadcast(c("<red>The boss could not spawn."));
            stop(r.id, false);
            return;
        }
        r.boss.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, -1, 0));
        setAttr(r.boss, Attribute.GENERIC_KNOCKBACK_RESISTANCE, 1);
        Location l = r.boss.getLocation();
        l.getWorld().strikeLightningEffect(l);
        l.getWorld().playSound(l, Sound.ENTITY_WITHER_SPAWN, 2f, 0.7f);
        Bukkit.broadcast(c(bd.name() + " <gray>rose at <white>" + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ()));
    }

    private Player pick(List<Player> l) { return l.get(rng.nextInt(l.size())); }

    private void bossSkills(Running r, String kind) {
        LivingEntity b = r.boss;
        if (b == null || !b.isValid() || b.isDead()) return;
        Location at = b.getLocation();
        World w = at.getWorld();
        for (Location l : r.marks) strike(l, 3.2, lightningDmg());
        r.marks.clear();
        List<Player> close = playersNear(at, 28);
        if (close.isEmpty()) return;
        boolean rage = b.getHealth() < maxHp(b) * 0.5;
        int mod = rage ? 2 : 1;
        int t = r.ticks;
        if (rage) {
            b.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 1));
            b.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 40, 1));
            w.spawnParticle(Particle.FLAME, at, 15, 0.5, 1, 0.5, 0.05);
        }
        if (t % (200 / mod) == 0) aoe(at, 8, 10, 0.3, 0.9);
        if (t % (260 / mod) == 0) {
            for (int i = 0; i < Math.min(2, close.size()); i++) {
                Location l = pick(close).getLocation().clone();
                ring(l, 3.2, Particle.ELECTRIC_SPARK);
                r.marks.add(l);
            }
        }
        if (t % 500 == 0 && r.mobs.size() < 10 && !lagging) {
            for (int i = 0; i < 2; i++) spawnGeared(r, spot(pick(close), 8), EntityType.HUSK, "<light_purple>Boss Minion", 26, 2, false);
        }
        switch (kind) {
            case "blazeking" -> {
                if (t % (120 / mod) == 0) {
                    Player tg = pick(close);
                    Vector v = tg.getEyeLocation().toVector().subtract(b.getEyeLocation().toVector()).normalize();
                    for (int i = 0; i < 3; i++) {
                        Vector dir = v.clone().add(new Vector(rng.nextDouble() * 0.2 - 0.1, rng.nextDouble() * 0.1, rng.nextDouble() * 0.2 - 0.1));
                        SmallFireball f = w.spawn(b.getEyeLocation().add(v), SmallFireball.class, x -> { x.setIsIncendiary(false); tag(x); });
                        f.setDirection(dir);
                        temp(f, 10);
                    }
                }
            }
            case "frostlord" -> {
                if (t % (160 / mod) == 0) {
                    aoe(at, 10, 7, 0.3, 0.4);
                    w.spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 1, 0), 120, 5, 1, 5, 0.05);
                    for (Player p : playersNear(at, 10)) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 2));
                        p.setFreezeTicks(p.getMaxFreezeTicks() + 40);
                    }
                }
            }
            case "bruteking" -> {
                if (t % (140 / mod) == 0) {
                    Vector v = pick(close).getLocation().toVector().subtract(at.toVector()).setY(0);
                    if (v.lengthSquared() > 1) b.setVelocity(v.normalize().multiply(1.5).setY(0.35));
                }
            }
            case "witchqueen" -> {
                if (t % (200 / mod) == 0) {
                    for (Player p : close) {
                        p.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 1));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0));
                        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0));
                    }
                    b.setHealth(Math.min(maxHp(b), b.getHealth() + maxHp(b) * 0.04));
                }
            }
            case "colossus" -> {
                if (t % (180 / mod) == 0) aoe(at, 10, 14, 0.35, 1.1);
            }
            case "ravagerking" -> {
                if (t % (200 / mod) == 0) {
                    w.playSound(at, Sound.ENTITY_RAVAGER_ROAR, 2f, 0.6f);
                    for (Player p : playersNear(at, 12)) {
                        Vector v = p.getLocation().toVector().subtract(at.toVector()).setY(0);
                        if (v.lengthSquared() > 0) p.setVelocity(v.normalize().multiply(1.6).setY(0.5));
                        hurt(p, 9, 0.3);
                    }
                    if (r.mobs.size() < 10 && !lagging) {
                        for (int i = 0; i < 2; i++) spawnGeared(r, spot(pick(close), 8), EntityType.VEX, "<aqua>Spite Vex", 20, 1, false);
                    }
                }
            }
            default -> { }
        }
    }

    private void bossRewards(Location at) {
        List<Player> near = playersNear(at, 60);
        for (Player p : near) giveAll(p, roll("boss"));
        if (!near.isEmpty() && rng.nextDouble() < 0.25) give(near.get(rng.nextInt(near.size())), randomCustom());
    }

    // ================= deaths =================
    public void handleDeath(EntityDeathEvent e) {
        LivingEntity en = e.getEntity();
        if (!isEventEntity(en)) return;
        e.getDrops().clear();
        e.setDroppedExp(Math.min(e.getDroppedExp(), 6));
        Player k = en.getKiller();
        UUID id = en.getUniqueId();
        for (Running r : new ArrayList<>(running.values())) {
            if (!r.mobs.remove(id)) continue;
            if (BOSSES.containsKey(r.id) && r.boss != null && r.boss.getUniqueId().equals(id)) {
                e.setDroppedExp(300);
                bossRewards(en.getLocation());
                Bukkit.broadcast(c(title(r.id) + " <gold><bold>has been slain!"));
                stop(r.id, true);
                continue;
            }
            if (SWARMS.containsKey(r.id) && k != null) {
                giveAll(k, roll("mobdrop"));
                if (r.id.equals("goblins")) give(k, new ItemStack(Material.EMERALD, 1 + rng.nextInt(2)));
            }
            if (r.id.equals("chickens") && k != null && rng.nextDouble() < 0.35) giveAll(k, roll("mobdrop"));
            if (r.id.equals("pinata")) {
                List<ItemStack> loot = roll("medium");
                loot.addAll(roll("medium"));
                if (k != null) giveAll(k, loot);
                else for (ItemStack is : loot) dropItem(en.getWorld(), en.getLocation(), is);
            }
            if (r.id.equals("bounty")) {
                if (k != null) giveAll(k, roll("big"));
                else for (ItemStack is : roll("big")) dropItem(en.getWorld(), en.getLocation(), is);
                stop(r.id, true);
                continue;
            }
            if (r.id.equals("treasure") && r.guards.remove(id) && r.guards.isEmpty() && r.spot != null) {
                Location at = en.getLocation();
                for (ItemStack is : roll("medium")) dropItem(at.getWorld(), at, is);
                for (ItemStack is : roll("medium")) dropItem(at.getWorld(), at, is);
                Bukkit.broadcast(c("<yellow><bold>The treasure has been unlocked!"));
                r.spot = null;
                r.rest = 300;
            }
            if (r.id.equals("gauntlet") && r.mobs.isEmpty()) waveCleared(r, en.getLocation());
        }
    }
}
