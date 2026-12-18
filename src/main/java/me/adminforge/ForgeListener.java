package me.adminforge;

import org.bukkit.Particle;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.Bukkit;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

import static me.adminforge.ItemRegistry.c;

public class ForgeListener implements Listener {

    private final AdminForge plugin;
    private final ItemRegistry items;
    private final Map<UUID, Map<Ability, Long>> cooldowns = new HashMap<>();
    private final Random rng = new Random();

    public ForgeListener(AdminForge plugin) {
        this.plugin = plugin;
        this.items = plugin.items();
    }

    // ---------- Right-click abilities ----------
    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        String name = items.getAbility(e.getItem());
        if (name == null) return;

        Ability a;
        try { a = Ability.valueOf(name); } catch (IllegalArgumentException ex) { return; }

        if (a != Ability.BARRIER) e.setCancelled(true); // the shield must still block
        Player p = e.getPlayer();
        long now = System.currentTimeMillis();
        Map<Ability, Long> map = cooldowns.computeIfAbsent(p.getUniqueId(), k -> new EnumMap<>(Ability.class));
        long until = map.getOrDefault(a, 0L);
        if (until > now) {
            double left = (until - now) / 1000.0;
            p.sendActionBar(c("<red>" + a.display + " on cooldown: <yellow>" + String.format("%.1f", left) + "s"));
            return;
        }
        int cd = plugin.getConfig().getInt("cooldowns." + a.name(), a.defaultCooldown);
        map.put(a, now + cd * 1000L);
        a.cast(p);
        p.sendActionBar(c("<gold>⚡ " + a.display + "!"));
    }

    // ---------- Custom enchants in combat ----------
    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        Player p = null;
        if (e.getDamager() instanceof Player pl) p = pl;
        else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl) p = pl;
        if (p == null || !(e.getEntity() instanceof LivingEntity target)) return;

        ItemStack hand = p.getInventory().getItemInMainHand();
        if (items.getId(hand) == null) return;

        int lifesteal = items.getLevel(hand, "lifesteal");
        int thunder = items.getLevel(hand, "thunder");
        int venom = items.getLevel(hand, "venom");
        int frost = items.getLevel(hand, "frostbite");
        int exec = items.getLevel(hand, "executioner");
        int explosive = items.getLevel(hand, "explosive");

        if (exec > 0 && target.getHealth() < target.getMaxHealth() * 0.3)
            e.setDamage(e.getDamage() * (1 + 0.5 * exec));

        if (lifesteal > 0) {
            double heal = e.getFinalDamage() * 0.08 * lifesteal;
            p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + heal));
        }
        if (thunder > 0 && rng.nextDouble() < 0.12 * thunder) {
            target.getWorld().strikeLightningEffect(target.getLocation());
            target.damage(6 + thunder * 2);
        }
        if (items.getLevel(hand, "wither") > 0)
            target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 0));
        if (items.getLevel(hand, "blind") > 0 && rng.nextDouble() < 0.25)
            target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 0));
        if (items.getLevel(hand, "uplift") > 0 && rng.nextDouble() < 0.2)
            target.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 30, 1));
        if (venom > 0) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, venom - 1));
            if (venom >= 2) target.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 60, 0));
        }
        if (frost > 0) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60 * frost, frost));
            target.setFreezeTicks(80 * frost);
        }
        if (explosive > 0) {
            var loc = target.getLocation();
            target.getWorld().spawnParticle(Particle.EXPLOSION, loc, 1);
            for (Entity en : target.getNearbyEntities(3, 3, 3)) {
                if (en instanceof LivingEntity le && en != e.getDamager() && en != p && !(le instanceof ArmorStand))
                    le.damage(6 * explosive);
            }
        }
    }

    // ---------- Telepathy ----------
    @EventHandler(ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent e) {
        ItemStack hand = e.getPlayer().getInventory().getItemInMainHand();
        if (items.getLevel(hand, "telepathy") <= 0) return;
        PlayerInventory inv = e.getPlayer().getInventory();
        for (Item item : e.getItems()) {
            Map<Integer, ItemStack> left = inv.addItem(item.getItemStack());
            if (left.isEmpty()) item.remove();
            else item.setItemStack(left.values().iterator().next());
        }
    }

    // ---------- Event extras ----------
    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        if (plugin.events().isEventEntity(e.getEntity())) e.blockList().clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        plugin.events().addViewer(e.getPlayer());
        Player p = e.getPlayer();
        boolean first = !p.hasPlayedBefore();
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (p.isOnline()) plugin.starter().onJoin(p, first); }, 40L);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        plugin.events().onPlayerDeath(e.getEntity());
    }

    /** Leftover event mobs (crash, restart) are cleaned up when their chunk loads. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        plugin.events().sweep(e.getEntities());
    }

    /** Every event mob, projectile, TNT and fireball hits harder, and part of it ignores armor. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEventHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Entity src = e.getDamager();
        Entity owner = src;
        if (src instanceof Projectile pr && pr.getShooter() instanceof Entity sh) owner = sh;
        EventManager ev = plugin.events();
        if (!ev.isEventEntity(src) && !ev.isEventEntity(owner)) return;
        e.setDamage(e.getDamage() * plugin.getConfig().getDouble("mobs.damage-mult", 1.4));
        double pierce = plugin.getConfig().getDouble("mobs.armor-pierce", 0.2);
        if (pierce > 0) {
            final double extra = e.getDamage() * pierce;
            Bukkit.getScheduler().runTask(plugin, () -> ev.trueHurt(victim, extra));
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        plugin.events().handleDeath(e);
    }
}
