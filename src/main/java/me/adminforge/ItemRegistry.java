package me.adminforge;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public class ItemRegistry {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    public final NamespacedKey ID, ABILITY, ENCH, SET;
    private final Map<String, ForgeItem> items = new LinkedHashMap<>();
    private final Map<String, List<PotionEffect>> setBonuses = new HashMap<>();

    public static Component c(String s) {
        return MM.deserialize("<!italic>" + s);
    }

    /** Item definition */
    public static class ForgeItem {
        final String id, name;
        final Material mat;
        final List<String> lore = new ArrayList<>();
        final Map<Enchantment, Integer> ench = new LinkedHashMap<>();
        final Map<String, Integer> custom = new LinkedHashMap<>();
        String ability, set;
        Color color;

        ForgeItem(String id, Material mat, String name) { this.id = id; this.mat = mat; this.name = name; }
        ForgeItem lore(String... l) { lore.addAll(Arrays.asList(l)); return this; }
        ForgeItem e(Enchantment en, int lvl) { ench.put(en, lvl); return this; }
        ForgeItem custom(String n, int lvl) { custom.put(n, lvl); return this; }
        ForgeItem ability(Ability a) { ability = a.name(); return this; }
        ForgeItem set(String s) { set = s; return this; }
        ForgeItem color(Color c) { color = c; return this; }
    }

    public ItemRegistry(AdminForge plugin) {
        ID = new NamespacedKey(plugin, "forge_id");
        ABILITY = new NamespacedKey(plugin, "forge_ability");
        ENCH = new NamespacedKey(plugin, "forge_ench");
        SET = new NamespacedKey(plugin, "forge_set");
        registerDefaults();
    }

    private void add(ForgeItem f) { items.put(f.id, f); }

    private void registerDefaults() {
        // ---------- WEAPONS ----------
        add(new ForgeItem("godblade", Material.NETHERITE_SWORD, "<gradient:#ff0000:#ffaa00><bold>Godblade")
                .lore("<gray>A blade forged for admins only.")
                .e(Enchantment.SHARPNESS, 15).e(Enchantment.FIRE_ASPECT, 5).e(Enchantment.LOOTING, 7)
                .e(Enchantment.SWEEPING_EDGE, 7).e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1)
                .custom("lifesteal", 3).custom("executioner", 2).ability(Ability.SHOCKWAVE));

        add(new ForgeItem("thunder_axe", Material.NETHERITE_AXE, "<gradient:#55ffff:#ffff55><bold>Thunder Axe")
                .lore("<gray>Calls down the storm.")
                .e(Enchantment.SHARPNESS, 12).e(Enchantment.EFFICIENCY, 10).e(Enchantment.UNBREAKING, 10)
                .e(Enchantment.MENDING, 1).custom("thunder", 3).custom("venom", 2).ability(Ability.LIGHTNING));

        add(new ForgeItem("frostbrand", Material.DIAMOND_SWORD, "<gradient:#aaffff:#5555ff><bold>Frostbrand")
                .lore("<gray>Cold enough to stop a heart.")
                .e(Enchantment.SHARPNESS, 10).e(Enchantment.KNOCKBACK, 3).e(Enchantment.UNBREAKING, 10)
                .e(Enchantment.MENDING, 1).custom("frostbite", 3).ability(Ability.FREEZE));

        add(new ForgeItem("void_bow", Material.BOW, "<gradient:#aa00ff:#ff55ff><bold>Void Bow")
                .lore("<gray>Arrows that detonate on impact.")
                .e(Enchantment.POWER, 12).e(Enchantment.PUNCH, 4).e(Enchantment.FLAME, 1)
                .e(Enchantment.INFINITY, 1).e(Enchantment.UNBREAKING, 10)
                .custom("explosive", 2).custom("venom", 1));

        add(new ForgeItem("poseidon_trident", Material.TRIDENT, "<gradient:#00aaff:#00ffaa><bold>Poseidon's Wrath")
                .e(Enchantment.IMPALING, 10).e(Enchantment.LOYALTY, 5).e(Enchantment.CHANNELING, 1)
                .e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1).custom("thunder", 2));

        // ---------- ABILITY ITEMS ----------
        add(new ForgeItem("dragon_staff", Material.BLAZE_ROD, "<gradient:#ff5500:#ffaa00><bold>Dragon Staff")
                .lore("<gray>Hurls explosive dragon fire.").ability(Ability.FIREBALL).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("phase_rod", Material.END_ROD, "<gradient:#aa00ff:#5555ff><bold>Phase Rod")
                .lore("<gray>Slip through space.").ability(Ability.BLINK).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("life_stone", Material.NETHER_STAR, "<gradient:#ff5555:#ffaaaa><bold>Life Stone")
                .lore("<gray>Restore yourself instantly.").ability(Ability.HEAL).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("leap_feather", Material.FEATHER, "<gradient:#ffffff:#aaffff><bold>Leap Feather")
                .lore("<gray>Launch yourself forward.").ability(Ability.LAUNCH).e(Enchantment.UNBREAKING, 1));

        // ---------- NEW ITEMS ----------
        add(new ForgeItem("meteor_hammer", Material.MACE, "<gradient:#ff5500:#aa0000><bold>Meteor Hammer")
                .lore("<gray>Hits like a falling star.")
                .e(Enchantment.DENSITY, 7).e(Enchantment.WIND_BURST, 3).e(Enchantment.UNBREAKING, 10)
                .e(Enchantment.MENDING, 1).custom("thunder", 1).ability(Ability.SLAM));
        add(new ForgeItem("soul_reaper", Material.NETHERITE_HOE, "<gradient:#550000:#ff0055><bold>Soul Reaper")
                .lore("<gray>Every hit feeds you.")
                .e(Enchantment.SHARPNESS, 14).e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1)
                .custom("lifesteal", 5).custom("venom", 2).custom("executioner", 3));
        add(new ForgeItem("void_gauntlet", Material.ENDER_EYE, "<gradient:#5500aa:#aa55ff><bold>Void Gauntlet")
                .lore("<gray>Drag your enemies to you.").ability(Ability.PULL).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("sun_scepter", Material.LIGHTNING_ROD, "<gradient:#ffff55:#ffaa00><bold>Sun Scepter")
                .lore("<gray>Burns a line through anything.").ability(Ability.BEAM).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("aegis", Material.SHIELD, "<gradient:#55aaff:#ffffff><bold>Aegis")
                .lore("<gray>Right click for a short barrier.")
                .e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1).ability(Ability.BARRIER));
        add(new ForgeItem("storm_crossbow", Material.CROSSBOW, "<gradient:#55ffff:#0055ff><bold>Storm Crossbow")
                .lore("<gray>Triple bolts that call lightning.")
                .e(Enchantment.MULTISHOT, 1).e(Enchantment.QUICK_CHARGE, 3).e(Enchantment.UNBREAKING, 10)
                .e(Enchantment.MENDING, 1).custom("thunder", 3));
        add(new ForgeItem("archon_quiver", Material.AMETHYST_SHARD, "<gradient:#ff55ff:#55ffff><bold>Archon Quiver")
                .lore("<gray>Unleashes a fan of arrows.").ability(Ability.VOLLEY).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("seraph_wings", Material.ELYTRA, "<gradient:#ffffff:#ffdd55><bold>Seraph Wings")
                .lore("<gray>They never break.")
                .e(Enchantment.PROTECTION, 5).e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1));

        // ---------- v5 ABILITY ITEMS ----------
        add(new ForgeItem("grapple_hook", Material.TRIPWIRE_HOOK, "<gradient:#aaaaaa:#55ffff><bold>Grapple Hook")
                .lore("<gray>Yank yourself to any surface.").ability(Ability.GRAPPLE).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("blood_chalice", Material.RED_DYE, "<gradient:#aa0000:#ff5555><bold>Blood Chalice")
                .lore("<gray>Drain life from everything close.").ability(Ability.VAMPIRE).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("storm_caller", Material.BREEZE_ROD, "<gradient:#55ffff:#5555ff><bold>Storm Caller")
                .lore("<gray>Six bolts where you point.").ability(Ability.STORMCALL).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("earthshaker", Material.DIAMOND_AXE, "<gradient:#aa7733:#ffcc66><bold>Earthshaker")
                .lore("<gray>Splits the ground open.")
                .e(Enchantment.SHARPNESS, 11).e(Enchantment.EFFICIENCY, 8).e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1)
                .custom("executioner", 1).ability(Ability.QUAKE));
        add(new ForgeItem("chrono_clock", Material.CLOCK, "<gradient:#ffffff:#55ffff><bold>Chrono Clock")
                .lore("<gray>Freeze everything around you.").ability(Ability.TIMESTOP).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("phantom_dagger", Material.IRON_SWORD, "<gradient:#555588:#aa55ff><bold>Phantom Dagger")
                .lore("<gray>Dash through your enemies.")
                .e(Enchantment.SHARPNESS, 9).e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1)
                .custom("lifesteal", 2).custom("blind", 1).ability(Ability.DASH));
        add(new ForgeItem("judgement", Material.GOLDEN_SWORD, "<gradient:#ffff55:#ffffff><bold>Judgement")
                .lore("<gray>Smite what you aim at.")
                .e(Enchantment.SHARPNESS, 13).e(Enchantment.LOOTING, 5).e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1)
                .custom("executioner", 2).custom("thunder", 2).ability(Ability.SMITE));
        add(new ForgeItem("berserker_axe", Material.GOLDEN_AXE, "<gradient:#ff0000:#aa0000><bold>Berserker Axe")
                .lore("<gray>Rage makes you stronger.")
                .e(Enchantment.SHARPNESS, 12).e(Enchantment.EFFICIENCY, 8).e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1)
                .custom("lifesteal", 3).ability(Ability.RAGE));
        add(new ForgeItem("beast_horn", Material.GOAT_HORN, "<gradient:#aa7755:#ffddaa><bold>Beast Horn")
                .lore("<gray>Calls a pack of wolves.").ability(Ability.WOLVES).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("skyfall_quiver", Material.SPECTRAL_ARROW, "<gradient:#ffff55:#ff5555><bold>Skyfall Quiver")
                .lore("<gray>Arrows rain on your target.").ability(Ability.SKYFALL).e(Enchantment.UNBREAKING, 1));
        add(new ForgeItem("inferno_orb", Material.MAGMA_CREAM, "<gradient:#ff5500:#ffff00><bold>Inferno Orb")
                .lore("<gray>A ring of fire around you.").ability(Ability.NOVA).e(Enchantment.UNBREAKING, 1));

        registerThemes();

        // ---------- TOOLS ----------
        add(new ForgeItem("god_pickaxe", Material.NETHERITE_PICKAXE, "<gradient:#55ff55:#ffff55><bold>God Pickaxe")
                .lore("<gray>Drops go straight to your inventory.")
                .e(Enchantment.EFFICIENCY, 15).e(Enchantment.FORTUNE, 7).e(Enchantment.UNBREAKING, 10)
                .e(Enchantment.MENDING, 1).custom("telepathy", 1));
        add(new ForgeItem("god_shovel", Material.NETHERITE_SHOVEL, "<gradient:#55ff55:#ffff55><bold>God Shovel")
                .e(Enchantment.EFFICIENCY, 15).e(Enchantment.FORTUNE, 7).e(Enchantment.UNBREAKING, 10)
                .e(Enchantment.MENDING, 1).custom("telepathy", 1));

        // ---------- ARMOR: TITAN (Protection VII) ----------
        titan("helmet", Material.NETHERITE_HELMET);
        titan("chestplate", Material.NETHERITE_CHESTPLATE);
        titan("leggings", Material.NETHERITE_LEGGINGS);
        titan("boots", Material.NETHERITE_BOOTS);
        setBonuses.put("titan", List.of(
                eff(PotionEffectType.RESISTANCE, 1), eff(PotionEffectType.STRENGTH, 1),
                eff(PotionEffectType.HASTE, 1), eff(PotionEffectType.FIRE_RESISTANCE, 0),
                eff(PotionEffectType.NIGHT_VISION, 0), eff(PotionEffectType.WATER_BREATHING, 0)));

        // ---------- ARMOR: PHANTOM (Protection VI) ----------
        phantom("helmet", Material.LEATHER_HELMET);
        phantom("chestplate", Material.LEATHER_CHESTPLATE);
        phantom("leggings", Material.LEATHER_LEGGINGS);
        phantom("boots", Material.LEATHER_BOOTS);
        setBonuses.put("phantom", List.of(
                eff(PotionEffectType.SPEED, 2), eff(PotionEffectType.JUMP_BOOST, 2),
                eff(PotionEffectType.NIGHT_VISION, 0), eff(PotionEffectType.REGENERATION, 0)));
    }

    /** Ids of the themed items: the normal random drops come from these. */
    final List<String> themed = new ArrayList<>();

    /** 10 themes x 10 pieces = 100 items. Weaker than the admin originals. */
    private void registerThemes() {
        theme("ember", "Ember", "#ff3300:#ffaa00", "executioner", "explosive", Ability.FIREBALL, Material.BLAZE_POWDER, PotionEffectType.FIRE_RESISTANCE);
        theme("tide", "Tide", "#0055ff:#00ffee", "frostbite", "lifesteal", Ability.PULL, Material.HEART_OF_THE_SEA, PotionEffectType.WATER_BREATHING);
        theme("granite", "Granite", "#777777:#ddccbb", "executioner", "uplift", Ability.SLAM, Material.CLAY_BALL, PotionEffectType.RESISTANCE);
        theme("gale", "Gale", "#aaffdd:#ffffff", "uplift", "thunder", Ability.LAUNCH, Material.PHANTOM_MEMBRANE, PotionEffectType.SPEED);
        theme("toxin", "Toxin", "#33aa00:#ccff00", "venom", "wither", Ability.PULL, Material.SPIDER_EYE, PotionEffectType.JUMP_BOOST);
        theme("radiant", "Radiant", "#ffee55:#ffffff", "lifesteal", "blind", Ability.BEAM, Material.GLOWSTONE_DUST, PotionEffectType.NIGHT_VISION);
        theme("shadow", "Shadow", "#333366:#9955ff", "blind", "wither", Ability.BLINK, Material.ECHO_SHARD, PotionEffectType.SPEED);
        theme("tempest", "Tempest", "#55ccff:#ffff55", "thunder", "frostbite", Ability.LIGHTNING, Material.PRISMARINE_CRYSTALS, PotionEffectType.HASTE);
        theme("bone", "Bone", "#eeeecc:#888866", "wither", "executioner", Ability.VOLLEY, Material.BONE, PotionEffectType.STRENGTH);
        theme("spirit", "Spirit", "#ffaadd:#aaddff", "lifesteal", "uplift", Ability.BARRIER, Material.GHAST_TEAR, PotionEffectType.REGENERATION);
    }

    private void theme(String key, String name, String colors, String first, String second,
                       Ability ability, Material relic, PotionEffectType bonus) {
        String g = "<gradient:" + colors + "><bold>" + name + " ";
        themedItem(key + "_sword", Material.DIAMOND_SWORD, g + "Blade").e(Enchantment.SHARPNESS, 6).custom(first, 1);
        themedItem(key + "_axe", Material.DIAMOND_AXE, g + "Cleaver").e(Enchantment.SHARPNESS, 5).e(Enchantment.EFFICIENCY, 5).custom(second, 1);
        themedItem(key + "_bow", Material.BOW, g + "Longbow").e(Enchantment.POWER, 6).custom(first, 1);
        themedItem(key + "_pickaxe", Material.DIAMOND_PICKAXE, g + "Pick").e(Enchantment.EFFICIENCY, 6).e(Enchantment.FORTUNE, 3);
        themedItem(key + "_shovel", Material.DIAMOND_SHOVEL, g + "Spade").e(Enchantment.EFFICIENCY, 6).custom("telepathy", 1);
        Material[] armor = {Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS};
        String[] piece = {"helmet", "chestplate", "leggings", "boots"};
        String[] label = {"Helm", "Plate", "Greaves", "Boots"};
        for (int i = 0; i < 4; i++) {
            themedItem(key + "_" + piece[i], armor[i], g + label[i]).e(Enchantment.PROTECTION, 4).set(key)
                    .lore("<gray>Wear all 4 " + name + " pieces for a set bonus.");
        }
        themedItem(key + "_relic", relic, g + "Relic").ability(ability).lore("<gray>A relic of " + name + ".");
        setBonuses.put(key, List.of(eff(bonus, 0)));
    }

    private ForgeItem themedItem(String id, Material m, String name) {
        ForgeItem f = new ForgeItem(id, m, name).e(Enchantment.UNBREAKING, 3);
        add(f);
        themed.add(id);
        return f;
    }

    private void titan(String piece, Material m) {
        ForgeItem f = new ForgeItem("titan_" + piece, m, "<gradient:#ffaa00:#ff5555><bold>Titan " + cap(piece))
                .lore("<gray>Wear all 4 pieces for the Titan set bonus:",
                      "<dark_gray>• <white>Resistance II, Strength II, Haste II",
                      "<dark_gray>• <white>Fire Resistance, Night Vision, Water Breathing")
                .e(Enchantment.PROTECTION, 7).e(Enchantment.THORNS, 5)
                .e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1).set("titan");
        if (piece.equals("helmet")) f.e(Enchantment.RESPIRATION, 5).e(Enchantment.AQUA_AFFINITY, 1);
        if (piece.equals("boots")) f.e(Enchantment.FEATHER_FALLING, 10).e(Enchantment.DEPTH_STRIDER, 5).e(Enchantment.SOUL_SPEED, 5);
        add(f);
    }

    private void phantom(String piece, Material m) {
        ForgeItem f = new ForgeItem("phantom_" + piece, m, "<gradient:#aa00ff:#ff55ff><bold>Phantom " + cap(piece))
                .lore("<gray>Wear all 4 pieces for the Phantom set bonus:",
                      "<dark_gray>• <white>Speed III, Jump Boost III",
                      "<dark_gray>• <white>Night Vision, Regeneration")
                .e(Enchantment.PROTECTION, 6).e(Enchantment.THORNS, 3)
                .e(Enchantment.UNBREAKING, 10).e(Enchantment.MENDING, 1)
                .set("phantom").color(Color.fromRGB(110, 0, 170));
        if (piece.equals("boots")) f.e(Enchantment.FEATHER_FALLING, 10);
        add(f);
    }

    private PotionEffect eff(PotionEffectType t, int amp) {
        return new PotionEffect(t, 240, amp, true, false, true);
    }

    private static String cap(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    // ---------- building ----------
    public Set<String> ids() { return items.keySet(); }
    public boolean has(String id) { return items.containsKey(id); }

    public ItemStack build(String id, int amount) {
        ForgeItem f = items.get(id);
        if (f == null) return null;
        ItemStack is = new ItemStack(f.mat, Math.max(1, amount));
        ItemMeta m = is.getItemMeta();
        m.displayName(c(f.name));

        List<Component> lore = new ArrayList<>();
        for (var en : f.custom.entrySet())
            lore.add(c("<light_purple>" + cap(en.getKey()) + " " + roman(en.getValue())));
        if (!f.custom.isEmpty()) lore.add(Component.empty());
        for (String l : f.lore) lore.add(c(l));
        if (f.ability != null) {
            Ability a = Ability.valueOf(f.ability);
            lore.add(Component.empty());
            lore.add(c("<gold>⚡ Ability: <yellow>" + a.display + " <gray>(Right Click)"));
        }
        lore.add(Component.empty());
        lore.add(c("<dark_gray>AdminForge • Admin Item"));
        m.lore(lore);

        for (var en : f.ench.entrySet()) m.addEnchant(en.getKey(), en.getValue(), true);
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        if (f.color != null && m instanceof LeatherArmorMeta lm) lm.setColor(f.color);

        PersistentDataContainer pdc = m.getPersistentDataContainer();
        pdc.set(ID, PersistentDataType.STRING, f.id);
        if (f.ability != null) pdc.set(ABILITY, PersistentDataType.STRING, f.ability);
        if (f.set != null) pdc.set(SET, PersistentDataType.STRING, f.set);
        if (!f.custom.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            f.custom.forEach((k, v) -> sb.append(k).append('=').append(v).append(';'));
            pdc.set(ENCH, PersistentDataType.STRING, sb.toString());
        }
        is.setItemMeta(m);
        return is;
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n < r.length ? r[n] : String.valueOf(n);
    }

    // ---------- reading ----------
    private String str(ItemStack is, NamespacedKey k) {
        if (is == null || !is.hasItemMeta()) return null;
        return is.getItemMeta().getPersistentDataContainer().get(k, PersistentDataType.STRING);
    }

    public String getId(ItemStack is) { return str(is, ID); }
    public String getAbility(ItemStack is) { return str(is, ABILITY); }
    public String getSet(ItemStack is) { return str(is, SET); }

    public int getLevel(ItemStack is, String ench) {
        String s = str(is, ENCH);
        if (s == null) return 0;
        for (String part : s.split(";")) {
            String[] kv = part.split("=");
            if (kv.length == 2 && kv[0].equals(ench)) {
                try { return Integer.parseInt(kv[1]); } catch (NumberFormatException ignored) { }
            }
        }
        return 0;
    }

    public void applySetBonuses(Player p) {
        Map<String, Integer> count = new HashMap<>();
        for (ItemStack a : p.getInventory().getArmorContents()) {
            String s = getSet(a);
            if (s != null) count.merge(s, 1, Integer::sum);
        }
        count.forEach((s, n) -> {
            if (n >= 4 && setBonuses.containsKey(s))
                for (PotionEffect e : setBonuses.get(s)) p.addPotionEffect(e);
        });
    }
}
