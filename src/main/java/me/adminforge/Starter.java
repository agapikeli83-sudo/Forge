package me.adminforge;

import org.bukkit.NamespacedKey;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import static me.adminforge.ItemRegistry.c;

/** Free plain diamond kit (no enchants) for players with under N minutes of playtime. */
public class Starter {

    private final AdminForge plugin;
    private final NamespacedKey claimed;

    public Starter(AdminForge plugin) {
        this.plugin = plugin;
        this.claimed = new NamespacedKey(plugin, "starter_claimed");
    }

    private int limit() { return plugin.getConfig().getInt("starter.minutes", 80); }

    public long minutes(Player p) {
        Statistic st = null;
        for (String n : new String[]{"PLAY_ONE_MINUTE", "PLAY_TIME"}) {
            try { st = Statistic.valueOf(n); break; } catch (IllegalArgumentException ignored) { }
        }
        return st == null ? 0 : p.getStatistic(st) / 20 / 60;
    }

    public boolean hasClaimed(Player p) {
        return p.getPersistentDataContainer().has(claimed, PersistentDataType.BYTE);
    }

    public void onJoin(Player p, boolean first) {
        if (!plugin.getConfig().getBoolean("starter.enabled", true) || hasClaimed(p)) return;
        if (first && plugin.getConfig().getBoolean("starter.give-on-first-join", true)) { claim(p); return; }
        long m = minutes(p);
        if (m < limit()) p.sendMessage(c("<green>Free starter kit available: <yellow>/starter <gray>(" + (limit() - m) + " min left to claim)"));
    }

    /** /starter */
    public void command(Player p) {
        if (!plugin.getConfig().getBoolean("starter.enabled", true)) { p.sendMessage(c("<red>The starter kit is disabled.")); return; }
        if (hasClaimed(p)) { p.sendMessage(c("<red>You already claimed your starter kit.")); return; }
        if (minutes(p) >= limit()) {
            p.sendMessage(c("<red>The starter kit is only for players under " + limit() + " minutes of playtime."));
            return;
        }
        claim(p);
    }

    private void claim(Player p) {
        for (String entry : plugin.getConfig().getStringList("kits." + plugin.getConfig().getString("starter.kit", "starter"))) {
            ItemStack is = plugin.events().parse(entry);
            if (is == null) continue;
            p.getInventory().addItem(is).values().forEach(l -> p.getWorld().dropItemNaturally(p.getLocation(), l));
        }
        p.getPersistentDataContainer().set(claimed, PersistentDataType.BYTE, (byte) 1);
        p.sendMessage(c("<green><bold>Starter kit received! <gray>Good luck out there."));
    }
}
