package me.adminforge;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

import static me.adminforge.ItemRegistry.c;

public class ForgeCommand implements CommandExecutor, TabCompleter, Listener {

    private final AdminForge plugin;

    public ForgeCommand(AdminForge plugin) { this.plugin = plugin; }

    // ================= GUI =================
    private static class Menu implements InventoryHolder {
        final String type;
        Inventory inv;
        Menu(String type) { this.type = type; }
        @Override public Inventory getInventory() { return inv; }
    }

    private Inventory menu(String type, int size, String title) {
        Menu h = new Menu(type);
        h.inv = Bukkit.createInventory(h, size, c(title));
        return h.inv;
    }

    private ItemStack icon(Material m, String name, String... lore) {
        ItemStack is = new ItemStack(m);
        ItemMeta meta = is.getItemMeta();
        meta.displayName(c(name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) l.add(c(s));
        meta.lore(l);
        is.setItemMeta(meta);
        return is;
    }

    private void openMain(Player p) {
        Inventory inv = menu("main", 27, "<gradient:#ff5555:#ffaa00><bold>AdminForge");
        inv.setItem(11, icon(Material.NETHER_STAR, "<yellow><bold>Items", "<gray>Click to browse custom items"));
        inv.setItem(13, icon(Material.CHEST, "<aqua><bold>Kits", "<gray>Click to browse kits"));
        inv.setItem(15, icon(Material.BEACON, "<red><bold>Events", "<gray>Click to start events"));
        p.openInventory(inv);
    }

    private void openItems(Player p) { openItems(p, 0); }

    private void openItems(Player p, int page) {
        List<String> ids = new ArrayList<>(plugin.items().ids());
        int pages = (ids.size() + 44) / 45;
        Inventory inv = menu("items:" + page, 54, "<yellow><bold>Items " + (page + 1) + "/" + pages);
        for (int i = page * 45; i < Math.min(ids.size(), page * 45 + 45); i++) {
            inv.setItem(i - page * 45, plugin.items().build(ids.get(i), 1));
        }
        if (page > 0) inv.setItem(45, icon(Material.ARROW, "<yellow>Previous page"));
        inv.setItem(49, icon(Material.BARRIER, "<red>Back"));
        if (page < pages - 1) inv.setItem(53, icon(Material.ARROW, "<yellow>Next page"));
        p.openInventory(inv);
    }

    private void openKits(Player p) {
        Inventory inv = menu("kits", 27, "<aqua><bold>AdminForge Kits");
        ConfigurationSection ks = plugin.getConfig().getConfigurationSection("kits");
        int slot = 0;
        if (ks != null) {
            for (String kit : ks.getKeys(false)) {
                if (slot >= 18) break;
                List<String> lore = new ArrayList<>();
                lore.add("<gray>Left-click: give to yourself");
                lore.add("<gray>Right-click: give to ALL players");
                lore.add("");
                for (String line : ks.getStringList(kit)) lore.add("<dark_gray>• <white>" + line);
                inv.setItem(slot++, icon(Material.ENDER_CHEST, "<aqua><bold>" + kit, lore.toArray(new String[0])));
            }
        }
        inv.setItem(22, icon(Material.BARRIER, "<red>Back"));
        p.openInventory(inv);
    }

    private void openEvents(Player p) { openEvents(p, 0); }

    private void openEvents(Player p, int page) {
        List<String> ids = EventManager.EVENT_IDS;
        int pages = (ids.size() + 44) / 45;
        Inventory inv = menu("events:" + page, 54, "<red><bold>AdminForge Events " + (page + 1) + "/" + pages);
        for (int i = page * 45; i < Math.min(ids.size(), page * 45 + 45); i++) {
            String id = ids.get(i);
            boolean on = plugin.events().isRunning(id);
            inv.setItem(i - page * 45, icon(EventManager.icon(id), EventManager.title(id),
                    "<gray>" + EventManager.desc(id), EventManager.category(id), "",
                    on ? "<green>RUNNING - click to stop" : "<gray>Click to start"));
        }
        if (page > 0) inv.setItem(45, icon(Material.ARROW, "<yellow>Previous page"));
        inv.setItem(46, icon(Material.BEACON, "<light_purple><bold>CHAOS", "<gray>Start 6 random events"));
        inv.setItem(47, icon(Material.ENDER_EYE, "<aqua><bold>Random", "<gray>Start 1 random event"));
        inv.setItem(49, icon(Material.BARRIER, "<red>Back"));
        inv.setItem(51, icon(Material.CLOCK, "<green><bold>Lag info / clear",
                "<gray>TPS: <white>" + String.format("%.1f", plugin.events().tps()),
                "<gray>Event mobs: <white>" + plugin.events().liveMobs(),
                "<gray>Click: remove all event mobs and items"));
        inv.setItem(52, icon(Material.RED_CONCRETE, "<red><bold>Stop ALL"));
        if (page < pages - 1) inv.setItem(53, icon(Material.ARROW, "<yellow>Next page"));
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!p.hasPermission("adminforge.admin")) { p.closeInventory(); return; }
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        ItemStack it = e.getCurrentItem();
        if (it == null || it.getType() == Material.AIR) return;
        int slot = e.getSlot();

        switch (m.type.split(":")[0]) {
            case "main" -> {
                if (slot == 11) openItems(p);
                else if (slot == 13) openKits(p);
                else if (slot == 15) openEvents(p);
            }
            case "items" -> {
                if (slot == 49) { openMain(p); return; }
                if (slot == 45 || slot == 53) {
                    openItems(p, Integer.parseInt(m.type.split(":")[1]) + (slot == 53 ? 1 : -1));
                    return;
                }
                String id = plugin.items().getId(it);
                if (id != null) give(p, plugin.items().build(id, 1));
            }
            case "kits" -> {
                if (slot == 22) { openMain(p); return; }
                String kit = plainName(it);
                if (e.isRightClick()) {
                    for (Player t : Bukkit.getOnlinePlayers()) giveKit(t, kit);
                    p.sendMessage(c("<green>Gave kit <yellow>" + kit + "<green> to everyone."));
                } else {
                    giveKit(p, kit);
                    p.sendMessage(c("<green>Gave yourself kit <yellow>" + kit + "<green>."));
                }
            }
            case "events" -> {
                int page = Integer.parseInt(m.type.split(":")[1]);
                if (slot == 49) { openMain(p); return; }
                if (slot == 45) { openEvents(p, Math.max(0, page - 1)); return; }
                if (slot == 53) { openEvents(p, page + 1); return; }
                int sec = plugin.getConfig().getInt("events.default-seconds", 180);
                if (slot == 52) plugin.events().stopAll(true);
                else if (slot == 51) p.sendMessage(c("<green>Removed <yellow>" + plugin.events().clearAll() + "<green> event entities."));
                else if (slot == 46) plugin.events().startRandom(6, sec);
                else if (slot == 47) plugin.events().startRandom(1, sec);
                else if (slot < 45) {
                    int i = page * 45 + slot;
                    if (i >= EventManager.EVENT_IDS.size()) return;
                    String id = EventManager.EVENT_IDS.get(i);
                    if (!plugin.events().stop(id, true)) plugin.events().start(id, sec);
                }
                openEvents(p, page);
            }
        }
    }

    private String plainName(ItemStack it) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(it.getItemMeta().displayName());
    }

    // ================= helpers =================
    private void give(Player p, ItemStack is) {
        if (is == null) return;
        p.getInventory().addItem(is).values().forEach(l -> p.getWorld().dropItemNaturally(p.getLocation(), l));
    }

    private boolean giveKit(Player p, String kit) {
        List<String> entries = plugin.getConfig().getStringList("kits." + kit);
        if (entries.isEmpty()) return false;
        for (String e : entries) give(p, plugin.events().parse(e));
        return true;
    }

    private String findKit(String name) {
        ConfigurationSection ks = plugin.getConfig().getConfigurationSection("kits");
        if (ks == null) return null;
        for (String k : ks.getKeys(false)) if (k.equalsIgnoreCase(name)) return k;
        return null;
    }

    private int amount(String[] a, int idx) {
        if (a.length <= idx) return 1;
        try { return Math.max(1, Math.min(64, Integer.parseInt(a[idx]))); } catch (NumberFormatException e) { return 1; }
    }

    private void help(CommandSender s) {
        s.sendMessage(c("<gradient:#ff5555:#ffaa00><bold>AdminForge <gray>commands:"));
        s.sendMessage(c("<yellow>/forge <gray>- open the GUI"));
        s.sendMessage(c("<yellow>/forge list <gray>- list items"));
        s.sendMessage(c("<yellow>/forge give <player> <item> [amount]"));
        s.sendMessage(c("<yellow>/forge giveall <item> [amount]"));
        s.sendMessage(c("<yellow>/forge kit <list|give> <player|all> <kit>"));
        s.sendMessage(c("<yellow>/forge event <start|stop|list> [events...|all] [seconds]"));
        s.sendMessage(c("<yellow>/forge event info <event>"));
        s.sendMessage(c("<yellow>/forge random [count] [seconds] <gray>- start random events"));
        s.sendMessage(c("<yellow>/forge lag <gray>- TPS and event load"));
        s.sendMessage(c("<yellow>/forge clear <gray>- remove all event mobs and items"));
        s.sendMessage(c("<yellow>/forge auto <on|off|status> <gray>- scheduled random events"));
        s.sendMessage(c("<yellow>/forge heal [player|all]"));
        s.sendMessage(c("<yellow>/forge reload"));
    }

    // ================= command =================
    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (cmd.getName().equalsIgnoreCase("starter")) {
            if (s instanceof Player sp) plugin.starter().command(sp); else s.sendMessage("Players only.");
            return true;
        }
        if (!s.hasPermission("adminforge.admin")) {
            s.sendMessage(c("<red>You don't have permission."));
            return true;
        }
        if (a.length == 0) {
            if (s instanceof Player p) openMain(p); else help(s);
            return true;
        }
        switch (a[0].toLowerCase()) {
            case "list" -> s.sendMessage(c("<yellow>Items: <white>" + String.join(", ", plugin.items().ids())));
            case "lag" -> {
                EventManager ev = plugin.events();
                s.sendMessage(c("<gradient:#55ff55:#ffff55><bold>AdminForge lag report"));
                s.sendMessage(c("<yellow>TPS: <white>" + String.format("%.1f", ev.tps()) + (ev.isLagging() ? " <red>(spawns paused)" : " <green>(ok)")));
                s.sendMessage(c("<yellow>Event mobs: <white>" + ev.liveMobs() + "<gray>/" + plugin.getConfig().getInt("lag.max-event-mobs", 180)));
                s.sendMessage(c("<yellow>Tracked items/projectiles: <white>" + ev.tempCount()));
                s.sendMessage(c("<yellow>Running: <white>" + (ev.runningIds().isEmpty() ? "none" : String.join(", ", ev.runningIds()))));
                for (org.bukkit.World w : Bukkit.getWorlds()) s.sendMessage(c("<gray>" + w.getName() + ": <white>" + w.getEntities().size() + " entities"));
            }
            case "clear" -> s.sendMessage(c("<green>Removed <yellow>" + plugin.events().clearAll() + "<green> event entities."));
            case "random" -> {
                int count = 1, sec = plugin.getConfig().getInt("events.default-seconds", 180);
                try {
                    if (a.length > 1) count = Math.max(1, Math.min(10, Integer.parseInt(a[1])));
                    if (a.length > 2) sec = Math.max(5, Integer.parseInt(a[2]));
                } catch (NumberFormatException ex) { s.sendMessage(c("<red>/forge random [count] [seconds]")); return true; }
                List<String> started = plugin.events().startRandom(count, sec);
                s.sendMessage(c("<green>Started: <white>" + (started.isEmpty() ? "nothing" : String.join(", ", started))));
            }
            case "auto" -> {
                String m = a.length > 1 ? a[1].toLowerCase() : "status";
                if (m.equals("on") || m.equals("off")) plugin.getConfig().set("auto-events.enabled", m.equals("on"));
                s.sendMessage(c("<yellow>Auto events: " + (plugin.getConfig().getBoolean("auto-events.enabled") ? "<green>ON" : "<red>OFF")
                        + " <gray>(every " + plugin.getConfig().getInt("auto-events.interval-minutes", 30) + " min; on/off lasts until restart, edit config.yml to keep it)"));
            }
            case "heal" -> {
                List<Player> targets = new ArrayList<>();
                if (a.length < 2) { if (s instanceof Player sp) targets.add(sp); }
                else if (a[1].equalsIgnoreCase("all")) targets.addAll(Bukkit.getOnlinePlayers());
                else { Player t = Bukkit.getPlayerExact(a[1]); if (t != null) targets.add(t); }
                if (targets.isEmpty()) { s.sendMessage(c("<red>No player found.")); return true; }
                for (Player t : targets) {
                    t.setHealth(t.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
                    t.setFoodLevel(20);
                    t.setSaturation(20f);
                    t.setFireTicks(0);
                }
                s.sendMessage(c("<green>Healed " + targets.size() + " player(s)."));
            }
            case "reload" -> { plugin.reloadConfig(); s.sendMessage(c("<green>Config reloaded.")); }
            case "give" -> {
                if (a.length < 3) { s.sendMessage(c("<red>/forge give <player> <item> [amount]")); return true; }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) { s.sendMessage(c("<red>Player not found.")); return true; }
                ItemStack is = plugin.items().build(a[2].toLowerCase(), amount(a, 3));
                if (is == null) { s.sendMessage(c("<red>Unknown item. Try /forge list")); return true; }
                give(t, is);
                s.sendMessage(c("<green>Gave <yellow>" + a[2] + "<green> to " + t.getName() + "."));
            }
            case "giveall" -> {
                if (a.length < 2) { s.sendMessage(c("<red>/forge giveall <item> [amount]")); return true; }
                if (!plugin.items().has(a[1].toLowerCase())) { s.sendMessage(c("<red>Unknown item.")); return true; }
                for (Player t : Bukkit.getOnlinePlayers()) give(t, plugin.items().build(a[1].toLowerCase(), amount(a, 2)));
                s.sendMessage(c("<green>Gave <yellow>" + a[1] + "<green> to everyone online."));
            }
            case "kit" -> {
                if (a.length >= 2 && a[1].equalsIgnoreCase("list")) {
                    ConfigurationSection ks = plugin.getConfig().getConfigurationSection("kits");
                    s.sendMessage(c("<yellow>Kits: <white>" + (ks == null ? "none" : String.join(", ", ks.getKeys(false)))));
                    return true;
                }
                if (a.length < 4 || !a[1].equalsIgnoreCase("give")) {
                    s.sendMessage(c("<red>/forge kit give <player|all> <kit>")); return true;
                }
                String kit = findKit(a[3]);
                if (kit == null) { s.sendMessage(c("<red>Unknown kit.")); return true; }
                if (a[2].equalsIgnoreCase("all")) {
                    for (Player t : Bukkit.getOnlinePlayers()) giveKit(t, kit);
                    s.sendMessage(c("<green>Gave kit <yellow>" + kit + "<green> to everyone."));
                } else {
                    Player t = Bukkit.getPlayerExact(a[2]);
                    if (t == null) { s.sendMessage(c("<red>Player not found.")); return true; }
                    giveKit(t, kit);
                    s.sendMessage(c("<green>Gave kit <yellow>" + kit + "<green> to " + t.getName() + "."));
                }
            }
            case "event" -> {
                if (a.length < 2) { s.sendMessage(c("<red>/forge event <start|stop|list>")); return true; }
                switch (a[1].toLowerCase()) {
                    case "list" -> {
                        StringBuilder sb = new StringBuilder();
                        for (String id : EventManager.EVENT_IDS) sb.append(plugin.events().isRunning(id) ? "<green>" : "<white>").append(id).append("<gray>, ");
                        s.sendMessage(c("<yellow>Events (" + EventManager.EVENT_IDS.size() + "): " + sb));
                    }
                    case "info" -> {
                        if (a.length < 3 || !EventManager.EVENT_IDS.contains(a[2].toLowerCase())) { s.sendMessage(c("<red>/forge event info <event>")); return true; }
                        String id = a[2].toLowerCase();
                        s.sendMessage(c(EventManager.title(id) + " <gray>- " + EventManager.desc(id)));
                        s.sendMessage(c(EventManager.category(id)));
                    }
                    case "stop" -> {
                        if (a.length < 3 || a[2].equalsIgnoreCase("all")) plugin.events().stopAll(true);
                        else if (!plugin.events().stop(a[2].toLowerCase(), true)) s.sendMessage(c("<red>That event isn't running."));
                    }
                    case "start" -> {
                        if (a.length < 3) { s.sendMessage(c("<red>/forge event start <event...|all> [seconds]")); return true; }
                        int sec = plugin.getConfig().getInt("events.default-seconds", 120);
                        int end = a.length;
                        if (a[end - 1].matches("\\d{1,5}")) sec = Math.max(5, Integer.parseInt(a[--end]));
                        for (int i = 2; i < end; i++) {
                            String want = a[i].toLowerCase();
                            for (String id : EventManager.EVENT_IDS) {
                                if ((want.equals("all") || want.equals(id)) && !plugin.events().start(id, sec))
                                    s.sendMessage(c("<red>" + id + " is already running."));
                            }
                            if (!want.equals("all") && !EventManager.EVENT_IDS.contains(want))
                                s.sendMessage(c("<red>Unknown event: " + want));
                        }
                    }
                    default -> help(s);
                }
            }
            default -> help(s);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        if (!s.hasPermission("adminforge.admin")) return List.of();
        List<String> out = new ArrayList<>();
        List<String> players = new ArrayList<>();
        Bukkit.getOnlinePlayers().forEach(p -> players.add(p.getName()));
        if (a.length == 1) out.addAll(List.of("list", "give", "giveall", "kit", "event", "reload", "lag", "clear", "random", "auto", "heal"));
        else if (a.length == 2) {
            switch (a[0].toLowerCase()) {
                case "give" -> out.addAll(players);
                case "giveall" -> out.addAll(plugin.items().ids());
                case "kit" -> out.addAll(List.of("list", "give"));
                case "event" -> out.addAll(List.of("start", "stop", "list", "info"));
                case "auto" -> out.addAll(List.of("on", "off", "status"));
                case "heal" -> { out.addAll(players); out.add("all"); }
            }
        } else if (a.length == 3) {
            switch (a[0].toLowerCase()) {
                case "give" -> out.addAll(plugin.items().ids());
                case "kit" -> { out.addAll(players); out.add("all"); }
                case "event" -> { if (!a[1].equalsIgnoreCase("list")) { out.addAll(EventManager.EVENT_IDS); out.add("all"); } }
            }
        } else if (a.length == 4 && a[0].equalsIgnoreCase("kit")) {
            ConfigurationSection ks = plugin.getConfig().getConfigurationSection("kits");
            if (ks != null) out.addAll(ks.getKeys(false));
        }
        String last = a[a.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
