package me.adminforge;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.HashSet;
import java.util.Set;

public enum Ability {
    SHOCKWAVE("Shockwave", 8),
    LIGHTNING("Thunder Strike", 6),
    BLINK("Blink", 3),
    FIREBALL("Dragon Fireball", 2),
    FREEZE("Frost Nova", 10),
    HEAL("Life Surge", 30),
    LAUNCH("Sky Leap", 5),
    SLAM("Meteor Slam", 12),
    PULL("Void Pull", 10),
    BEAM("Solar Beam", 8),
    BARRIER("Aegis", 30),
    VOLLEY("Arrow Storm", 9),
    GRAPPLE("Grapple Hook", 4),
    VAMPIRE("Blood Drain", 14),
    STORMCALL("Storm Call", 16),
    QUAKE("Earthquake", 14),
    TIMESTOP("Time Stop", 40),
    DASH("Phantom Dash", 5),
    SMITE("Judgement", 12),
    RAGE("Berserk", 45),
    WOLVES("Beast Call", 35),
    SKYFALL("Skyfall", 20),
    NOVA("Fire Nova", 12);

    private static final Random RNG = new Random();

    public final String display;
    public final int defaultCooldown;

    Ability(String display, int defaultCooldown) {
        this.display = display;
        this.defaultCooldown = defaultCooldown;
    }

    public void cast(Player p) {
        World w = p.getWorld();
        Location loc = p.getLocation();
        switch (this) {
            case SLAM -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 40, 2));
                for (Entity en : p.getNearbyEntities(6, 4, 6)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) {
                        le.damage(18, p);
                        le.setFireTicks(100);
                        le.setVelocity(new Vector(0, 1.1, 0));
                    }
                }
                w.spawnParticle(Particle.FLAME, loc, 200, 3, 0.3, 3, 0.15);
                w.spawnParticle(Particle.EXPLOSION_EMITTER, loc, 1);
                w.playSound(loc, Sound.BLOCK_ANVIL_LAND, 1f, 0.5f);
            }
            case PULL -> {
                for (Entity en : p.getNearbyEntities(12, 6, 12)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) {
                        Vector v = loc.toVector().subtract(le.getLocation().toVector());
                        if (v.lengthSquared() > 1) le.setVelocity(v.normalize().multiply(1.3).setY(0.4));
                        le.damage(6, p);
                    }
                }
                w.spawnParticle(Particle.PORTAL, loc, 250, 4, 1, 4, 0.5);
                w.playSound(loc, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.5f);
            }
            case BEAM -> {
                Location at = p.getEyeLocation().clone();
                Vector step = at.getDirection();
                Set<Entity> hit = new HashSet<>();
                for (int i = 0; i < 25; i++) {
                    at.add(step);
                    w.spawnParticle(Particle.END_ROD, at, 3, 0.1, 0.1, 0.1, 0.01);
                    for (Entity en : w.getNearbyEntities(at, 1.2, 1.2, 1.2)) {
                        if (en instanceof LivingEntity le && en != p && !(le instanceof ArmorStand) && hit.add(en)) {
                            le.damage(15, p);
                            le.setFireTicks(100);
                        }
                    }
                }
                w.playSound(loc, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.8f);
            }
            case BARRIER -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 120, 3));
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 200, 2));
                w.spawnParticle(Particle.END_ROD, loc.clone().add(0, 1, 0), 80, 1, 1, 1, 0.05);
                w.playSound(loc, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.8f);
            }
            case VOLLEY -> {
                Vector dir = p.getEyeLocation().getDirection();
                for (int i = -3; i <= 3; i++) {
                    Arrow a = p.launchProjectile(Arrow.class);
                    Vector side = new Vector(-dir.getZ(), 0, dir.getX()).multiply(i * 0.08);
                    a.setVelocity(dir.clone().multiply(2.8).add(side));
                    a.setDamage(8);
                    a.setFireTicks(200);
                    a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                }
                w.playSound(loc, Sound.ENTITY_ARROW_SHOOT, 1f, 0.6f);
            }
            case SHOCKWAVE -> {
                for (Entity en : p.getNearbyEntities(8, 4, 8)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) {
                        le.damage(12, p);
                        Vector v = le.getLocation().toVector().subtract(loc.toVector()).setY(0);
                        if (v.lengthSquared() > 0) le.setVelocity(v.normalize().multiply(1.6).setY(0.6));
                    }
                }
                w.spawnParticle(Particle.EXPLOSION_EMITTER, loc, 1);
                w.spawnParticle(Particle.CLOUD, loc, 80, 4, 0.3, 4, 0.1);
                w.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.8f);
            }
            case LIGHTNING -> {
                Location eye = p.getEyeLocation();
                Vector dir = eye.getDirection();
                RayTraceResult r = w.rayTrace(eye, dir, 40, FluidCollisionMode.NEVER, true, 0.5, en -> en != p);
                Location t = r != null ? r.getHitPosition().toLocation(w) : eye.clone().add(dir.clone().multiply(40));
                w.strikeLightningEffect(t);
                w.spawnParticle(Particle.ELECTRIC_SPARK, t, 60, 1.5, 1, 1.5, 0.2);
                for (Entity en : w.getNearbyEntities(t, 4, 4, 4)) {
                    if (en instanceof LivingEntity le && en != p && !(le instanceof ArmorStand)) {
                        le.damage(16, p);
                        le.setFireTicks(80);
                    }
                }
            }
            case BLINK -> {
                Location eye = p.getEyeLocation();
                Vector dir = eye.getDirection();
                RayTraceResult r = w.rayTraceBlocks(eye, dir, 14, FluidCollisionMode.NEVER, true);
                double dist = r != null ? Math.max(0, eye.distance(r.getHitPosition().toLocation(w)) - 1) : 14;
                Location dest = loc.clone().add(dir.clone().multiply(dist));
                w.spawnParticle(Particle.PORTAL, loc, 60, 0.4, 1, 0.4, 0.5);
                p.teleport(dest);
                w.spawnParticle(Particle.PORTAL, dest, 60, 0.4, 1, 0.4, 0.5);
                w.playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
            }
            case FIREBALL -> {
                LargeFireball f = p.launchProjectile(LargeFireball.class);
                f.setYield(4f);
                f.setIsIncendiary(false);
                w.playSound(loc, Sound.ENTITY_BLAZE_SHOOT, 1f, 0.7f);
            }
            case FREEZE -> {
                for (Entity en : p.getNearbyEntities(7, 4, 7)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) {
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 4));
                        le.setFreezeTicks(300);
                        le.damage(4, p);
                    }
                }
                w.spawnParticle(Particle.SNOWFLAKE, loc.clone().add(0, 1, 0), 150, 3.5, 1, 3.5, 0.05);
                w.playSound(loc, Sound.BLOCK_GLASS_BREAK, 1f, 0.6f);
            }
            case HEAL -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.INSTANT_HEALTH, 1, 10));
                p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 400, 4));
                p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 2));
                w.spawnParticle(Particle.HEART, loc.clone().add(0, 1.5, 0), 20, 0.6, 0.6, 0.6);
                w.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            }
            case LAUNCH -> {
                Vector v = loc.getDirection().multiply(2.2).setY(0.6);
                p.setVelocity(v);
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 120, 0));
                w.spawnParticle(Particle.CLOUD, loc, 30, 0.3, 0.1, 0.3, 0.05);
                w.playSound(loc, Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.2f);
            }

            case GRAPPLE -> {
                Location eye = p.getEyeLocation();
                RayTraceResult hit = w.rayTraceBlocks(eye, eye.getDirection(), 40, FluidCollisionMode.NEVER, true);
                if (hit == null) return;
                Vector to = hit.getHitPosition().subtract(loc.toVector());
                double dist = to.length();
                if (dist < 1) return;
                p.setVelocity(to.normalize().multiply(Math.min(2.4, 0.6 + dist / 12)).add(new Vector(0, 0.35, 0)));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 60, 0));
                w.spawnParticle(Particle.CRIT, loc.clone().add(0, 1, 0), 25, 0.3, 0.5, 0.3, 0.1);
                w.playSound(loc, Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.5f);
            }
            case VAMPIRE -> {
                double total = 0;
                for (Entity en : p.getNearbyEntities(5, 3, 5)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) { le.damage(7, p); total += 7; }
                }
                p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + total * 0.6));
                w.spawnParticle(Particle.HEART, loc.clone().add(0, 1.5, 0), 15, 0.6, 0.6, 0.6);
                w.spawnParticle(Particle.DAMAGE_INDICATOR, loc.clone().add(0, 1, 0), 30, 2, 0.5, 2, 0.1);
                w.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 1f, 0.5f);
            }
            case STORMCALL -> {
                Location eye = p.getEyeLocation();
                Vector dir = eye.getDirection();
                RayTraceResult r = w.rayTrace(eye, dir, 40, FluidCollisionMode.NEVER, true, 0.5, en -> en != p);
                Location t = r != null ? r.getHitPosition().toLocation(w) : eye.clone().add(dir.clone().multiply(40));
                for (int i = 0; i < 6; i++) {
                    Location s = t.clone().add(RNG.nextInt(11) - 5, 0, RNG.nextInt(11) - 5);
                    w.strikeLightningEffect(s);
                    for (Entity en : w.getNearbyEntities(s, 3, 3, 3)) {
                        if (en instanceof LivingEntity le && en != p && !(le instanceof ArmorStand)) { le.damage(14, p); le.setFireTicks(60); }
                    }
                }
            }
            case QUAKE -> {
                for (Entity en : p.getNearbyEntities(9, 3, 9)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) {
                        le.damage(10, p);
                        le.setVelocity(new Vector(0, 0.9, 0));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 3));
                    }
                }
                w.spawnParticle(Particle.EXPLOSION, loc, 12, 4, 0.2, 4, 0);
                w.playSound(loc, Sound.BLOCK_ANVIL_LAND, 1f, 0.4f);
            }
            case TIMESTOP -> {
                AdminForge pl = JavaPlugin.getPlugin(AdminForge.class);
                List<Mob> frozen = new ArrayList<>();
                for (Entity en : p.getNearbyEntities(12, 6, 12)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) {
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 6));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 2));
                        if (le instanceof Mob mb) { mb.setAI(false); frozen.add(mb); }
                    }
                }
                Bukkit.getScheduler().runTaskLater(pl, () -> { for (Mob mb : frozen) if (mb.isValid()) mb.setAI(true); }, 100L);
                w.spawnParticle(Particle.END_ROD, loc.clone().add(0, 1, 0), 120, 5, 1.5, 5, 0.02);
                w.playSound(loc, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.5f);
            }
            case DASH -> {
                Vector dir = loc.getDirection().setY(0.05).normalize();
                Set<Entity> hit = new HashSet<>();
                for (int i = 1; i <= 9; i++) {
                    Location at = loc.clone().add(dir.clone().multiply(i)).add(0, 1, 0);
                    w.spawnParticle(Particle.CLOUD, at, 4, 0.2, 0.2, 0.2, 0.02);
                    for (Entity en : w.getNearbyEntities(at, 1.5, 1.5, 1.5)) {
                        if (en instanceof LivingEntity le && en != p && !(le instanceof ArmorStand) && hit.add(en)) le.damage(10, p);
                    }
                }
                p.setVelocity(dir.multiply(2.2).setY(0.1));
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20, 4));
                w.playSound(loc, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.5f);
            }
            case SMITE -> {
                Location eye = p.getEyeLocation();
                Vector dir = eye.getDirection();
                RayTraceResult r = w.rayTrace(eye, dir, 40, FluidCollisionMode.NEVER, true, 0.6, en -> en != p);
                Location t = r != null ? r.getHitPosition().toLocation(w) : eye.clone().add(dir.clone().multiply(40));
                for (int i = 0; i < 3; i++) w.strikeLightningEffect(t);
                for (Entity en : w.getNearbyEntities(t, 3.5, 3.5, 3.5)) {
                    if (en instanceof LivingEntity le && en != p && !(le instanceof ArmorStand)) { le.damage(22, p); le.setFireTicks(100); }
                }
            }
            case RAGE -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 160, 2));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 160, 1));
                p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 160, 0));
                w.spawnParticle(Particle.ANGRY_VILLAGER, loc.clone().add(0, 2, 0), 12, 0.5, 0.5, 0.5);
                w.playSound(loc, Sound.ENTITY_RAVAGER_ROAR, 1f, 1f);
            }
            case WOLVES -> {
                AdminForge pl = JavaPlugin.getPlugin(AdminForge.class);
                for (int i = 0; i < 4; i++) {
                    Wolf wolf = w.spawn(loc.clone().add(RNG.nextInt(5) - 2, 0, RNG.nextInt(5) - 2), Wolf.class);
                    wolf.setOwner(p);
                    wolf.setTamed(true);
                    wolf.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 400, 2));
                    wolf.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 400, 1));
                    wolf.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 400, 1));
                    Bukkit.getScheduler().runTaskLater(pl, () -> {
                        if (wolf.isValid()) { wolf.getWorld().spawnParticle(Particle.CLOUD, wolf.getLocation(), 10, 0.3, 0.3, 0.3, 0.02); wolf.remove(); }
                    }, 400L);
                }
                w.playSound(loc, Sound.ENTITY_WOLF_HOWL, 1f, 1f);
            }
            case SKYFALL -> {
                AdminForge pl = JavaPlugin.getPlugin(AdminForge.class);
                Location eye = p.getEyeLocation();
                Vector dir = eye.getDirection();
                RayTraceResult r = w.rayTrace(eye, dir, 50, FluidCollisionMode.NEVER, true, 0.6, en -> en != p);
                Location t = r != null ? r.getHitPosition().toLocation(w) : eye.clone().add(dir.clone().multiply(50));
                List<Arrow> arrows = new ArrayList<>();
                for (int i = 0; i < 14; i++) {
                    Location s = t.clone().add(RNG.nextInt(9) - 4, 18, RNG.nextInt(9) - 4);
                    Arrow a = w.spawn(s, Arrow.class);
                    a.setShooter(p);
                    a.setVelocity(new Vector(0, -2.5, 0));
                    a.setDamage(9);
                    a.setCritical(true);
                    a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                    arrows.add(a);
                }
                Bukkit.getScheduler().runTaskLater(pl, () -> { for (Arrow a : arrows) if (a.isValid()) a.remove(); }, 80L);
                w.playSound(loc, Sound.ENTITY_ARROW_SHOOT, 1f, 0.5f);
            }
            case NOVA -> {
                for (Entity en : p.getNearbyEntities(7, 3, 7)) {
                    if (en instanceof LivingEntity le && !(le instanceof ArmorStand)) {
                        le.damage(12, p);
                        le.setFireTicks(120);
                        Vector v = le.getLocation().toVector().subtract(loc.toVector()).setY(0);
                        if (v.lengthSquared() > 0) le.setVelocity(v.normalize().multiply(0.8).setY(0.3));
                    }
                }
                w.spawnParticle(Particle.FLAME, loc.clone().add(0, 1, 0), 200, 3.5, 0.5, 3.5, 0.1);
                w.playSound(loc, Sound.ITEM_FIRECHARGE_USE, 1f, 0.6f);
            }
        }
    }
}
