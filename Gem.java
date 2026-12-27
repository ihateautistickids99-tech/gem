package me.gems;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

import static me.gems.Gem.Type.*;
import static org.bukkit.potion.PotionEffectType.*;

/** All 34 gems. Edit numbers here to rebalance, then rebuild. */
public enum Gem {
    EMBER("Ember", Material.BLAZE_POWDER, 0xFF6A00, Particle.FLAME, pas(FIRE_RESISTANCE, 0),
        a("Fireball Lance", BEAM, 6, 25).burn(5),
        a("Flame Ring", NOVA, 5, 35).burn(6),
        a("Inferno", STRIKE, 9, 70).burn(8)),
    FROST("Frost", Material.PRISMARINE_CRYSTALS, 0x9BE7FF, Particle.SNOWFLAKE, null,
        a("Ice Spike", BEAM, 5, 22).fx(SLOWNESS, 2, 4).chill(),
        a("Glide", DASH, 1.4, 18),
        a("Absolute Zero", NOVA, 6, 75).fx(SLOWNESS, 5, 5).chill()),
    STORM("Storm", Material.NETHER_STAR, 0x8899FF, Particle.ELECTRIC_SPARK, null,
        a("Zap", STRIKE, 5, 24),
        a("Gust Burst", SHOCK, 3, 30),
        a("Thunderstorm", STORMFALL, 7, 80)),
    TIDE("Tide", Material.HEART_OF_THE_SEA, 0x2277FF, Particle.SPLASH, pas(WATER_BREATHING, 0),
        a("Riptide", DASH, 1.8, 18),
        a("Whirlpool", PULL, 3, 35).fx(SLOWNESS, 1, 4),
        a("Ocean Blessing", AURA, 20, 60).fx(DOLPHINS_GRACE, 0, 20)),
    TERRA("Terra", Material.EMERALD, 0x3FA34D, Particle.COMPOSTER, pas(RESISTANCE, 0),
        a("Quake", TOSS, 4, 30),
        a("Stone Skin", BUFF, 10, 45).fx(RESISTANCE, 2, 10),
        a("Earthshatter", SHOCK, 10, 75).fx(SLOWNESS, 2, 5)),
    GALE("Gale", Material.FEATHER, 0xDDFFEE, Particle.CLOUD, fall(SPEED, 0),
        a("Updraft", LEAP, 1.3, 14),
        a("Tornado", TOSS, 3, 35).fx(SLOW_FALLING, 0, 3),
        a("Jet Stream", BUFF, 12, 50).fx(SPEED, 3, 12)),
    SHADOW("Shadow", Material.BLACK_DYE, 0x555566, Particle.SMOKE, pas(NIGHT_VISION, 0),
        a("Shadow Step", BLINK, 10, 16),
        a("Vanish", BUFF, 10, 45).fx(INVISIBILITY, 0, 10),
        a("Blackout", NOVA, 4, 60).fx(DARKNESS, 0, 8)),
    RADIANT("Radiant", Material.GLOWSTONE_DUST, 0xFFF599, Particle.END_ROD, null,
        a("Light Beam", BEAM, 6, 22).fx(GLOWING, 0, 8),
        a("Flashbang", NOVA, 2, 40).fx(BLINDNESS, 0, 5),
        a("Sanctuary", HEAL, 12, 60)),
    VOID("Void", Material.ENDER_EYE, 0x6A0DAD, Particle.REVERSE_PORTAL, null,
        a("Rift Step", BLINK, 14, 20),
        a("Singularity", PULL, 6, 40),
        a("Oblivion", STRIKE, 11, 90).fx(WITHER, 1, 6)),
    NATURE("Nature", Material.SLIME_BALL, 0x77DD44, Particle.HAPPY_VILLAGER, pas(SATURATION, 0),
        a("Vine Snare", BEAM, 3, 25).fx(SLOWNESS, 6, 4),
        a("Bloom", HEAL, 8, 35),
        a("Wild Growth", AURA, 10, 60).fx(REGENERATION, 2, 10)),
    VENOM("Venom", Material.FERMENTED_SPIDER_EYE, 0x66AA00, Particle.WITCH, null,
        a("Toxic Spit", BEAM, 4, 20).fx(POISON, 1, 6),
        a("Plague Cloud", NOVA, 3, 35).fx(POISON, 1, 8),
        a("Neurotoxin", STRIKE, 7, 65).fx(NAUSEA, 0, 8)),
    BLOOD("Blood", Material.REDSTONE, 0xCC0022, Particle.CRIT, null,
        a("Leech", DRAIN, 5, 22),
        a("Frenzy", BUFF, 10, 45).fx(STRENGTH, 1, 10),
        a("Crimson Feast", NOVA_DRAIN, 7, 80)),
    CRYSTAL("Crystal", Material.AMETHYST_SHARD, 0xCC88FF, Particle.ENCHANT, null,
        a("Shard Volley", VOLLEY, 5, 22),
        a("Prism Shield", BUFF, 15, 45).fx(ABSORPTION, 2, 15),
        a("Shatter", SHOCK, 9, 60)),
    IRON("Iron", Material.IRON_NUGGET, 0xBBBBBB, Particle.CRIT, pas(RESISTANCE, 0),
        a("Charge", DASH, 1.5, 20),
        a("Magnetize", PULL, 3, 30),
        a("Juggernaut", BUFF, 12, 75).fx(HEALTH_BOOST, 4, 20)),
    PHANTOM("Phantom", Material.PHANTOM_MEMBRANE, 0x88AACC, Particle.SOUL, fall(null, 0),
        a("Swoop", LEAP, 1.5, 18),
        a("Fade", BUFF, 8, 40).fx(INVISIBILITY, 0, 8),
        a("Nightmare", NOVA, 6, 65).fx(BLINDNESS, 0, 6)),
    ENDER("Ender", Material.ENDER_PEARL, 0x11CCAA, Particle.PORTAL, null,
        a("Blink", BLINK, 8, 10),
        a("Switch", SWAP, 0, 30),
        a("Banish", TOSS, 6, 60).fx(LEVITATION, 2, 4)),
    SOLAR("Solar", Material.SUNFLOWER, 0xFFCC00, Particle.WAX_ON, pas(FIRE_RESISTANCE, 0),
        a("Sunray", BEAM, 7, 26).burn(4),
        a("Zenith", BUFF, 12, 45).fx(STRENGTH, 0, 12),
        a("Supernova", NOVA, 10, 90).burn(6)),
    LUNAR("Lunar", Material.QUARTZ, 0xC8D0FF, Particle.END_ROD, pas(NIGHT_VISION, 0),
        a("Moonleap", LEAP, 1.6, 16),
        a("Tidal Pull", PULL, 4, 35),
        a("Eclipse", NOVA, 7, 70).fx(DARKNESS, 0, 7)),
    STAR("Star", Material.FIREWORK_STAR, 0xFF99DD, Particle.FIREWORK, null,
        a("Starshot", VOLLEY, 3, 18),
        a("Comet Dash", DASH, 2.0, 22),
        a("Meteor Shower", STORMFALL, 6, 85).burn(4)),
    VOLT("Volt", Material.COPPER_INGOT, 0xFFEE33, Particle.ELECTRIC_SPARK, pas(HASTE, 0),
        a("Arc", BEAM, 5, 16).fx(SLOWNESS, 3, 2),
        a("Overclock", BUFF, 10, 40).fx(SPEED, 2, 10),
        a("Discharge", SHOCK, 8, 55).fx(WEAKNESS, 1, 6)),
    MAGMA("Magma", Material.MAGMA_CREAM, 0xCC4400, Particle.FLAME, pas(FIRE_RESISTANCE, 0),
        a("Lava Surge", DASH, 1.3, 20),
        a("Eruption", TOSS, 6, 40).burn(5),
        a("Molten Core", BUFF, 15, 60).fx(RESISTANCE, 1, 15)),
    SAND("Sand", Material.GOLD_NUGGET, 0xE8D28A, Particle.ASH, null,
        a("Sand Blast", BEAM, 3, 20).fx(BLINDNESS, 0, 4),
        a("Dune Skate", BUFF, 10, 30).fx(SPEED, 2, 10),
        a("Quicksand", PULL, 5, 65).fx(SLOWNESS, 4, 6)),
    ECHO("Echo", Material.ECHO_SHARD, 0x006677, Particle.NOTE, null,
        a("Ping", NOVA, 1, 25).fx(GLOWING, 0, 10),
        a("Sonic Lance", BEAM, 9, 35),
        a("Resonance", SHOCK, 9, 65).fx(NAUSEA, 0, 6)),
    SOUL("Soul", Material.GHAST_TEAR, 0x66DDFF, Particle.SCULK_SOUL, null,
        a("Siphon", DRAIN, 4, 18),
        a("Spirit Walk", BUFF, 8, 40).fx(SPEED, 2, 8),
        a("Soul Harvest", NOVA_DRAIN, 8, 85)),
    TIME("Time", Material.CLOCK, 0xD4AF37, Particle.ENCHANT, null,
        a("Slow Field", NOVA, 0, 30).fx(SLOWNESS, 3, 6),
        a("Haste Warp", AURA, 10, 45).fx(SPEED, 1, 10),
        a("Rewind", REWIND, 0, 90)),
    GRAVITY("Gravity", Material.HEAVY_CORE, 0x445588, Particle.REVERSE_PORTAL, fall(null, 0),
        a("Lift", BEAM, 2, 25).fx(LEVITATION, 1, 3),
        a("Collapse", PULL, 5, 35),
        a("Zero G", NOVA, 3, 70).fx(LEVITATION, 2, 5)),
    MIRAGE("Mirage", Material.GLOW_INK_SAC, 0x33FFCC, Particle.GLOW, null,
        a("Sidestep", BLINK, 6, 9),
        a("Disorient", NOVA, 1, 35).fx(NAUSEA, 0, 10),
        a("Trade Places", SWAP, 0, 40)),
    FORTUNE("Fortune", Material.RABBIT_FOOT, 0x55FF55, Particle.HAPPY_VILLAGER, pas(LUCK, 1),
        a("Lucky Hop", LEAP, 1.0, 15),
        a("Jackpot", BUFF, 30, 90).fx(HERO_OF_THE_VILLAGE, 1, 30),
        a("Misfortune", STRIKE, 6, 55).fx(UNLUCK, 1, 20)),
    BEAST("Beast", Material.BONE, 0xAA7744, Particle.CRIT, pas(SPEED, 0),
        a("Pounce", LEAP, 1.1, 14),
        a("Roar", SHOCK, 2, 30).fx(WEAKNESS, 1, 6),
        a("Primal Rage", BUFF, 12, 70).fx(STRENGTH, 1, 12)),
    SCULK("Sculk", Material.DISC_FRAGMENT_5, 0x003344, Particle.SCULK_SOUL, pas(NIGHT_VISION, 0),
        a("Tendril", BEAM, 4, 22).fx(DARKNESS, 0, 5),
        a("Infest", NOVA, 4, 35).fx(MINING_FATIGUE, 2, 8),
        a("Warden's Wrath", STRIKE, 12, 90).fx(DARKNESS, 0, 8)),
    DRAGON("Dragon", Material.DRAGON_BREATH, 0xAA00CC, Particle.PORTAL, fall(null, 0),
        a("Wing Burst", LEAP, 1.8, 20),
        a("Dragon Breath", BEAM, 8, 30).fx(WITHER, 1, 4),
        a("Ancient Roar", SHOCK, 10, 80).fx(SLOWNESS, 2, 6)),
    SERAPH("Seraph", Material.GOLDEN_HORSE_ARMOR, 0xFFFFCC, Particle.END_ROD, fall(REGENERATION, 0),
        a("Ascend", LEAP, 1.7, 22),
        a("Purify", CLEANSE, 6, 40),
        a("Divine Grace", HEAL, 20, 100)),
    DECAY("Decay", Material.WITHER_ROSE, 0x444444, Particle.SMOKE, null,
        a("Rot", BEAM, 3, 22).fx(WITHER, 1, 6),
        a("Entropy", NOVA, 2, 40).fx(WEAKNESS, 1, 10),
        a("Deathmark", STRIKE, 8, 75).fx(WITHER, 2, 6)),
    MINER("Miner", Material.DIAMOND, 0x33DDEE, Particle.CRIT, pas(HASTE, 1),
        a("Ore Sense", BUFF, 30, 45).fx(NIGHT_VISION, 0, 30),
        a("Drill Rush", BUFF, 20, 60).fx(HASTE, 3, 20),
        a("Cave-In", TOSS, 8, 60).fx(MINING_FATIGUE, 1, 10));

    public enum Type { DASH, LEAP, BLINK, BEAM, DRAIN, NOVA, NOVA_DRAIN, SHOCK, PULL, TOSS, STRIKE,
        STORMFALL, VOLLEY, BUFF, AURA, HEAL, CLEANSE, SWAP, REWIND }

    public record Passive(PotionEffectType effect, int amp, boolean noFall) { }

    public record Ability(String name, Type type, double power, int cooldown,
                          PotionEffectType effect, int amp, int seconds, int fire, boolean freeze) {
        Ability fx(PotionEffectType e, int level, int secs) {
            return new Ability(name, type, power, cooldown, e, level, secs, fire, freeze);
        }
        Ability burn(int secs) {
            return new Ability(name, type, power, cooldown, effect, amp, seconds, secs, freeze);
        }
        Ability chill() {
            return new Ability(name, type, power, cooldown, effect, amp, seconds, fire, true);
        }
        public String describe() {
            String base = switch (type) {
                case DASH -> "Dash forward";
                case LEAP -> "Leap into the air (no fall damage)";
                case BLINK -> "Teleport up to " + (int) power + " blocks";
                case BEAM -> "Ranged hit on your target";
                case DRAIN -> "Steal health from your target";
                case NOVA -> "Hit all enemies around you";
                case NOVA_DRAIN -> "Drain all enemies around you";
                case SHOCK -> "Blast enemies away";
                case PULL -> "Drag enemies toward you";
                case TOSS -> "Launch enemies upward";
                case STRIKE -> "Lightning where you look";
                case STORMFALL -> "Repeated strikes around you";
                case VOLLEY -> "Fire " + (int) power + " arrows";
                case BUFF -> "Empower yourself";
                case AURA -> "Empower you and trusted players";
                case HEAL -> "Heal you and trusted players";
                case CLEANSE -> "Remove debuffs and heal allies";
                case SWAP -> "Swap places with your target";
                case REWIND -> "Return to where you were 5s ago";
            };
            if (effect != null) base += " + " + effect.getKey().getKey().replace('_', ' ') + " " + (amp + 1) + " (" + seconds + "s)";
            if (fire > 0) base += " + burn";
            if (freeze) base += " + freeze";
            return base;
        }
    }

    public final String display;
    public final Material icon;
    public final int color;
    public final Particle particle;
    public final Passive passive;
    public final List<Ability> abilities;

    Gem(String display, Material icon, int color, Particle particle, Passive passive,
        Ability first, Ability second, Ability third) {
        this.display = display;
        this.icon = icon;
        this.color = color;
        this.particle = particle;
        this.passive = passive;
        this.abilities = List.of(first, second, third);
    }

    private static Ability a(String name, Type type, double power, int cooldown) {
        return new Ability(name, type, power, cooldown, null, 0, 0, 0, false);
    }
    private static Passive pas(PotionEffectType e, int amp) { return new Passive(e, amp, false); }
    private static Passive fall(PotionEffectType e, int amp) { return new Passive(e, amp, true); }

    public static Gem parse(String s) {
        if (s == null) return null;
        for (Gem g : values()) if (g.name().equalsIgnoreCase(s)) return g;
        return null;
    }
}
