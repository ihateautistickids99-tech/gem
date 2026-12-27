package me.gems;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

public final class Abilities {
    private final GemsPlugin plugin;
    private final Map<UUID, Long> noFallUntil = new HashMap<>();
    private final Map<UUID, Deque<Location>> history = new HashMap<>();

    private static final List<PotionEffectType> BAD = List.of(
            PotionEffectType.SLOWNESS, PotionEffectType.MINING_FATIGUE, PotionEffectType.NAUSEA,
            PotionEffectType.BLINDNESS, PotionEffectType.HUNGER, PotionEffectType.WEAKNESS,
            PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.LEVITATION,
            PotionEffectType.GLOWING, PotionEffectType.DARKNESS, PotionEffectType.UNLUCK);

    public Abilities(GemsPlugin plugin) { this.plugin = plugin; }

    public boolean hasNoFall(UUID id) {
        return noFallUntil.getOrDefault(id, 0L) > System.currentTimeMillis();
    }

    /** Called every second so Rewind knows where you were. */
    public void recordPosition(Player p) {
        Deque<Location> d = history.computeIfAbsent(p.getUniqueId(), k -> new ArrayDeque<>());
        d.addLast(p.getLocation());
        while (d.size() > 6) d.removeFirst();
    }

    public void forget(UUID id) { history.remove(id); }

    /** Returns false if the ability did nothing, so no cooldown is charged. */
    public boolean cast(Player p, Gem g, Gem.Ability ab) {
        double power = ab.power();
        switch (ab.type()) {
            case DASH -> {
                p.setVelocity(p.getLocation().getDirection().multiply(power).setY(0.35));
                protectFall(p);
            }
            case LEAP -> {
                p.setVelocity(p.getLocation().getDirection().multiply(0.6).setY(power));
                protectFall(p);
            }
            case BLINK -> {
                RayTraceResult hit = p.rayTraceBlocks(power);
                Vector dir = p.getEyeLocation().getDirection();
                double dist = hit == null ? power
                        : Math.max(0, hit.getHitPosition().distance(p.getEyeLocation().toVector()) - 1);
                // step back until there is room for the player
                for (; dist >= 1; dist -= 0.5) {
                    Location to = p.getLocation().add(dir.clone().multiply(dist));
                    if (to.getBlock().isPassable() && to.clone().add(0, 1, 0).getBlock().isPassable()
                            && to.getWorld().getWorldBorder().isInside(to)) {
                        burst(g, p.getLocation());
                        p.setFallDistance(0);
                        p.teleport(to);
                        break;
                    }
                }
                if (dist < 1) return fail(p, "No room to teleport.");
            }
            case BEAM, DRAIN -> {
                LivingEntity t = target(p, 25);
                if (t == null) return fail(p, "No target in sight.");
                trail(g, p.getEyeLocation(), t.getEyeLocation());
                hit(p, t, ab, power);
                if (ab.type() == Gem.Type.DRAIN) heal(p, power);
            }
            case NOVA, NOVA_DRAIN, SHOCK, PULL, TOSS -> {
                List<LivingEntity> near = enemies(p, p.getLocation(), 7);
                if (near.isEmpty()) return fail(p, "No enemies nearby.");
                for (LivingEntity t : near) {
                    hit(p, t, ab, power);
                    Vector away = t.getLocation().toVector().subtract(p.getLocation().toVector());
                    if (away.lengthSquared() < 0.01) away = new Vector(1, 0, 0);
                    away.normalize();
                    switch (ab.type()) {
                        case SHOCK -> t.setVelocity(away.multiply(1.4).setY(0.5));
                        case PULL -> t.setVelocity(away.multiply(-0.9).setY(0.3));
                        case TOSS -> t.setVelocity(new Vector(0, 1.1, 0));
                        default -> { }
                    }
                    burst(g, t.getLocation());
                }
                if (ab.type() == Gem.Type.NOVA_DRAIN) heal(p, Math.min(12, near.size() * 3));
                ring(g, p.getLocation(), 7);
            }
            case STRIKE -> {
                Location at = aim(p, 25);
                if (at == null) return fail(p, "Aim at a block or enemy.");
                p.getWorld().strikeLightningEffect(at);
                for (LivingEntity t : enemies(p, at, 4)) hit(p, t, ab, power);
                ring(g, at, 4);
            }
            case STORMFALL -> storm(p, g, ab);
            case VOLLEY -> {
                for (int i = 0; i < (int) power; i++) {
                    Vector v = p.getEyeLocation().getDirection().multiply(2.5);
                    v.rotateAroundY(Math.toRadians((i - (power - 1) / 2) * 6));
                    Arrow arrow = p.launchProjectile(Arrow.class, v);
                    arrow.setDamage(2.0);
                    arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                    arrow.addScoreboardTag("gemarrow");
                }
            }
            case BUFF -> buff(p, ab);
            case AURA -> allies(p, 8).forEach(ally -> buff(ally, ab));
            case HEAL -> allies(p, 8).forEach(ally -> heal(ally, power));
            case CLEANSE -> allies(p, 8).forEach(ally -> {
                BAD.forEach(ally::removePotionEffect);
                ally.setFireTicks(0);
                ally.setFreezeTicks(0);
                heal(ally, power);
            });
            case SWAP -> {
                LivingEntity t = target(p, 20);
                if (t == null) return fail(p, "No target in sight.");
                Location mine = p.getLocation();
                Location theirs = t.getLocation();
                p.teleport(theirs);
                t.teleport(mine);
            }
            case REWIND -> {
                Deque<Location> d = history.get(p.getUniqueId());
                if (d == null || d.isEmpty() || !d.peekFirst().getWorld().equals(p.getWorld()))
                    return fail(p, "Nothing to rewind to yet.");
                burst(g, p.getLocation());
                p.setFallDistance(0);
                p.teleport(d.peekFirst());
                heal(p, 6);
                d.clear();
            }
        }
        burst(g, p.getLocation());
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 1f, 1.2f);
        return true;
    }

    private void storm(Player p, Gem g, Gem.Ability ab) {
        World world = p.getWorld();
        new BukkitRunnable() {
            int waves = 6;
            @Override public void run() {
                if (waves-- <= 0 || !p.isOnline() || p.isDead() || !p.getWorld().equals(world)) {
                    cancel();
                    return;
                }
                List<LivingEntity> near = enemies(p, p.getLocation(), 10);
                if (near.isEmpty()) return;
                LivingEntity t = near.get((int) (Math.random() * near.size()));
                world.strikeLightningEffect(t.getLocation());
                burst(g, t.getLocation());
                hit(p, t, ab, ab.power());
            }
        }.runTaskTimer(plugin, 0L, 12L);
    }

    private boolean valid(Player caster, Entity e) {
        if (!(e instanceof LivingEntity) || e instanceof ArmorStand || e.equals(caster) || e.isDead()) return false;
        if (e instanceof Tameable pet && caster.equals(pet.getOwner())) return false;
        if (e instanceof Player o) {
            return o.getGameMode() != GameMode.CREATIVE && o.getGameMode() != GameMode.SPECTATOR
                    && caster.canSee(o) && !plugin.isTrusted(caster, o.getUniqueId());
        }
        return true;
    }

    private List<LivingEntity> enemies(Player caster, Location at, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : at.getWorld().getNearbyEntities(at, radius, radius, radius))
            if (valid(caster, e)) out.add((LivingEntity) e);
        return out;
    }

    private List<Player> allies(Player p, double radius) {
        List<Player> out = new ArrayList<>();
        out.add(p);
        for (Player o : p.getWorld().getPlayers())
            if (!o.equals(p) && plugin.isTrusted(p, o.getUniqueId())
                    && o.getLocation().distanceSquared(p.getLocation()) <= radius * radius) out.add(o);
        return out;
    }

    /** First enemy in the crosshair that is not behind a wall. */
    private LivingEntity target(Player p, double range) {
        Location eye = p.getEyeLocation();
        RayTraceResult wall = p.rayTraceBlocks(range);
        if (wall != null) range = wall.getHitPosition().distance(eye.toVector());
        RayTraceResult r = p.getWorld().rayTraceEntities(eye, eye.getDirection(), range, 0.6, e -> valid(p, e));
        return r == null ? null : (LivingEntity) r.getHitEntity();
    }

    private Location aim(Player p, double range) {
        LivingEntity t = target(p, range);
        if (t != null) return t.getLocation();
        RayTraceResult r = p.rayTraceBlocks(range);
        return r == null ? null : r.getHitPosition().toLocation(p.getWorld());
    }

    private void hit(Player source, LivingEntity t, Gem.Ability ab, double damage) {
        if (damage > 0) t.damage(damage, source);
        if (ab.effect() != null)
            t.addPotionEffect(new PotionEffect(ab.effect(), ab.seconds() * 20, ab.amp()));
        if (ab.fire() > 0) t.setFireTicks(ab.fire() * 20);
        if (ab.freeze()) t.setFreezeTicks(t.getMaxFreezeTicks() + 100);
    }

    private void buff(Player p, Gem.Ability ab) {
        if (ab.effect() != null)
            p.addPotionEffect(new PotionEffect(ab.effect(), ab.seconds() * 20, ab.amp()));
    }

    private void heal(Player p, double amount) {
        AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
        if (max != null && !p.isDead()) p.setHealth(Math.min(max.getValue(), p.getHealth() + amount));
    }

    private void protectFall(Player p) {
        noFallUntil.put(p.getUniqueId(), System.currentTimeMillis() + 6000);
    }

    private boolean fail(Player p, String why) {
        p.sendMessage("§c" + why);
        return false;
    }

    private void burst(Gem g, Location at) {
        at.getWorld().spawnParticle(g.particle, at.clone().add(0, 1, 0), 30, 0.5, 0.7, 0.5, 0.05);
    }

    private void trail(Gem g, Location from, Location to) {
        Vector step = to.toVector().subtract(from.toVector());
        double len = step.length();
        if (len < 0.5) return;
        step.multiply(0.5 / len);
        Location point = from.clone();
        for (double d = 0; d < len; d += 0.5)
            from.getWorld().spawnParticle(g.particle, point.add(step), 2, 0, 0, 0, 0);
    }

    private void ring(Gem g, Location center, double r) {
        for (int i = 0; i < 40; i++) {
            double angle = Math.PI * 2 * i / 40;
            center.getWorld().spawnParticle(g.particle,
                    center.clone().add(Math.cos(angle) * r, 0.3, Math.sin(angle) * r), 2, 0, 0, 0, 0);
        }
    }
}
