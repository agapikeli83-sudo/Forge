package me.adminforge;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class AdminForge extends JavaPlugin {

    private ItemRegistry items;
    private EventManager events;
    private Starter starter;

    @Override
    public void onEnable() {
        // replace a 1.0 config so the new loot rain settings apply
        java.io.File cfg = new java.io.File(getDataFolder(), "config.yml");
        if (cfg.exists() && (!getConfig().contains("config-version", true) || getConfig().getInt("config-version", 0) < 7)) {
            java.io.File old = new java.io.File(getDataFolder(), "config-old-" + System.currentTimeMillis() + ".yml");
            if (cfg.renameTo(old)) getLogger().warning("Old config saved as " + old.getName());
        }
        saveDefaultConfig();
        reloadConfig();
        items = new ItemRegistry(this);
        events = new EventManager(this);
        starter = new Starter(this);

        Bukkit.getPluginManager().registerEvents(new ForgeListener(this), this);

        ForgeCommand cmd = new ForgeCommand(this);
        getCommand("forge").setExecutor(cmd);
        getCommand("forge").setTabCompleter(cmd);
        getCommand("starter").setExecutor(cmd);
        Bukkit.getPluginManager().registerEvents(cmd, this);

        // Full-set armor bonuses, refreshed every second
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (var p : Bukkit.getOnlinePlayers()) items.applySetBonuses(p);
        }, 20L, 20L);

        getLogger().info("AdminForge enabled with " + items.ids().size() + " items.");
    }

    @Override
    public void onDisable() {
        if (events != null) events.stopAll(false);
    }

    public ItemRegistry items() { return items; }
    public EventManager events() { return events; }
    public Starter starter() { return starter; }
}
