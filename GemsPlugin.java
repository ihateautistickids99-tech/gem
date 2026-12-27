package me.gems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;

import java.util.*;

public final class GemsPlugin extends JavaPlugin {
    public static final String ADMIN = "gems.admin";

    private NamespacedKey gemKey, tierKey, itemKey, trustKey;
    private final Map<String, Long> cooldowns = new HashMap<>();
    private Abilities abilities;
    private Menus menus;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        gemKey = new NamespacedKey(this, "gem");
        tierKey = new NamespacedKey(this, "tier");
        itemKey = new NamespacedKey(this, "item");
        trustKey = new NamespacedKey(this, "trust");
        abilities = new Abilities(this);
        menus = new Menus(this);
        getServer().getPluginManager().registerEvents(new GemListener(this), this);
        getServer().getPluginManager().registerEvents(menus, this);

        // passives + HUD twice a second, position history once a second
        Bukkit.getScheduler().runTaskTimer(this, () -> Bukkit.getOnlinePlayers().forEach(this::tick), 20L, 10L);
        Bukkit.getScheduler().runTaskTimer(this,
                () -> Bukkit.getOnlinePlayers().forEach(abilities::recordPosition), 20L, 20L);
        getLogger().info("Loaded " + Gem.values().length + " gems.");
    }

    public Abilities abilities() { return abilities; }

    // ---------- player data ----------

    public Gem gem(Player p) {
        return Gem.parse(p.getPersistentDataContainer().get(gemKey, PersistentDataType.STRING));
    }

    public int tier(Player p) {
        return p.getPersistentDataContainer().getOrDefault(tierKey, PersistentDataType.INTEGER, 1);
    }

    public void setGem(Player p, Gem gem, int tier) {
        Gem old = gem(p);
        if (old != null && old.passive != null && old.passive.effect() != null)
            p.removePotionEffect(old.passive.effect());
        PersistentDataContainer data = p.getPersistentDataContainer();
        data.set(gemKey, PersistentDataType.STRING, gem.name());
        data.set(tierKey, PersistentDataType.INTEGER, Math.max(1, Math.min(3, tier)));
        giveGemItem(p);
    }

    public Gem randomGem(Gem exclude) {
        List<Gem> pool = new ArrayList<>(List.of(Gem.values()));
        pool.remove(exclude);
        return pool.get((int) (Math.random() * pool.size()));
    }

    public boolean isTrusted(Player owner, UUID other) {
        return owner.getPersistentDataContainer()
                .getOrDefault(trustKey, PersistentDataType.STRING, "").contains(other.toString());
    }

    private void setTrusted(Player owner, UUID other, boolean trusted) {
        String list = owner.getPersistentDataContainer().getOrDefault(trustKey, PersistentDataType.STRING, "");
        list = list.replace(other + ";", "");
        if (trusted) list += other + ";";
        owner.getPersistentDataContainer().set(trustKey, PersistentDataType.STRING, list);
    }

    // ---------- items ----------

    public static Component text(String s, TextColor color) {
        return Component.text(s, color).decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack item(Material type, Component name, List<Component> lore, String tag) {
        ItemStack stack = new ItemStack(type);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        if (tag != null) meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, tag);
        stack.setItemMeta(meta);
        return stack;
    }

    public String tagOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
    }

    public boolean isGemItem(ItemStack stack) { return "gem".equals(tagOf(stack)); }

    public List<Component> gemLore(Gem g, int tier) {
        List<Component> lore = new ArrayList<>();
        lore.add(text("Tier " + tier + "/3", NamedTextColor.GOLD));
        if (g.passive != null) {
            String passive = "";
            if (g.passive.effect() != null)
                passive = g.passive.effect().getKey().getKey().replace('_', ' ') + " " + (g.passive.amp() + 1);
            if (g.passive.noFall()) passive += (passive.isEmpty() ? "" : ", ") + "no fall damage";
            lore.add(text("Passive: " + passive, NamedTextColor.AQUA));
        }
        for (int i = 0; i < 3; i++) {
            Gem.Ability ab = g.abilities.get(i);
            boolean open = i < tier;
            lore.add(text((open ? "✔ " : "✖ ") + (i + 1) + ". " + ab.name() + " (" + ab.cooldown() + "s)",
                    open ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY));
            lore.add(text("   " + ab.describe(), NamedTextColor.GRAY));
        }
        return lore;
    }

    public ItemStack gemIcon(Gem g, int tier, String tag) {
        return item(g.icon, text(g.display + " Gem", TextColor.color(g.color)), gemLore(g, tier), tag);
    }

    /** Removes old gem items and gives exactly one matching the player's data. */
    public void giveGemItem(Player p) {
        Gem g = gem(p);
        if (g == null) return;
        int slot = -1;
        ItemStack[] contents = p.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isGemItem(contents[i])) {
                if (slot < 0) slot = i;
                p.getInventory().setItem(i, null);
            }
        }
        if (isGemItem(p.getItemOnCursor())) p.setItemOnCursor(null);
        ItemStack stack = gemIcon(g, tier(p), "gem");
        if (slot >= 0) p.getInventory().setItem(slot, stack);
        else p.getInventory().addItem(stack).values()
                .forEach(left -> p.sendMessage("§cInventory full. Free a slot, then run /gems."));
    }

    public ItemStack trader() {
        return item(Material.RECOVERY_COMPASS, text("Gem Trader", NamedTextColor.LIGHT_PURPLE),
                List.of(text("Right-click to swap to a random new gem", NamedTextColor.GRAY)), "trader");
    }

    public ItemStack upgrader() {
        return item(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, text("Gem Upgrader", NamedTextColor.GOLD),
                List.of(text("Right-click to unlock your next ability", NamedTextColor.GRAY)), "upgrader");
    }

    // ---------- abilities ----------

    private String cooldownKey(Player p, Gem g, int index) {
        return p.getUniqueId() + ":" + g.name() + ":" + index;
    }

    private long secondsLeft(Player p, Gem g, int index) {
        long left = cooldowns.getOrDefault(cooldownKey(p, g, index), 0L) - System.currentTimeMillis();
        return left <= 0 ? 0 : (left + 999) / 1000;
    }

    public void use(Player p, int index) {
        Gem g = gem(p);
        if (g == null || p.isDead() || p.getGameMode() == org.bukkit.GameMode.SPECTATOR) return;
        Gem.Ability ab = g.abilities.get(index);
        if (index >= tier(p)) {
            p.sendMessage("§c" + ab.name() + " is locked. Use a Gem Upgrader.");
            return;
        }
        long left = secondsLeft(p, g, index);
        if (left > 0) {
            p.sendMessage("§c" + ab.name() + " is ready in " + left + "s.");
            return;
        }
        if (abilities.cast(p, g, ab)) {
            double scale = getConfig().getDouble("cooldown-multiplier", 1.0);
            cooldowns.put(cooldownKey(p, g, index),
                    System.currentTimeMillis() + (long) (ab.cooldown() * 1000 * scale));
        }
    }

    private void tick(Player p) {
        Gem g = gem(p);
        if (g == null) return;
        if (g.passive != null && g.passive.effect() != null) {
            // long enough that night vision does not flicker; never override a stronger effect
            p.addPotionEffect(new PotionEffect(g.passive.effect(), 300, g.passive.amp(), true, false, true));
        }
        if (!isGemItem(p.getInventory().getItemInMainHand())) return;
        Component bar = text(g.display + "  ", TextColor.color(g.color));
        for (int i = 0; i < 3; i++) {
            String name = g.abilities.get(i).name();
            long left = secondsLeft(p, g, i);
            if (i >= tier(p)) bar = bar.append(text("[" + name + " 🔒] ", NamedTextColor.DARK_GRAY));
            else if (left > 0) bar = bar.append(text("[" + name + " " + left + "s] ", NamedTextColor.RED));
            else bar = bar.append(text("[" + name + " ✔] ", NamedTextColor.GREEN));
        }
        p.sendActionBar(bar);
    }

    // ---------- commands ----------

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("ability")) {
            if (sender instanceof Player p && args.length == 1 && args[0].matches("[123]"))
                use(p, Integer.parseInt(args[0]) - 1);
            else sender.sendMessage("Usage: /ability <1|2|3>");
            return true;
        }
        if (args.length == 0) {
            if (sender instanceof Player p) {
                giveGemItem(p);
                menus.openMain(p);
            }
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if ((sub.equals("trust") || sub.equals("untrust")) && sender instanceof Player p && args.length == 2) {
            Player other = Bukkit.getPlayerExact(args[1]);
            if (other == null) p.sendMessage("§cThat player is not online.");
            else {
                setTrusted(p, other.getUniqueId(), sub.equals("trust"));
                p.sendMessage("§aDone: " + sub + " " + other.getName());
            }
            return true;
        }
        if (!sender.hasPermission(ADMIN)) {
            sender.sendMessage("§cOperators only.");
            return true;
        }
        Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[1]) : null;
        if (target != null && sub.equals("set")) {
            Gem g = Gem.parse(args[2]);
            int tier = args.length > 3 && args[3].matches("[123]") ? Integer.parseInt(args[3]) : 1;
            if (g == null) sender.sendMessage("§cUnknown gem.");
            else {
                setGem(target, g, tier);
                sender.sendMessage("§aSet " + target.getName() + " to " + g.display + " tier " + tier);
            }
        } else if (target != null && sub.equals("give")
                && (args[2].equalsIgnoreCase("trader") || args[2].equalsIgnoreCase("upgrader"))) {
            ItemStack stack = args[2].equalsIgnoreCase("trader") ? trader() : upgrader();
            if (args.length > 3 && args[3].matches("\\d{1,2}"))
                stack.setAmount(Math.max(1, Math.min(64, Integer.parseInt(args[3]))));
            target.getInventory().addItem(stack);
            sender.sendMessage("§aGiven.");
        } else {
            sender.sendMessage("/gems set <player> <gem> [tier]  |  /gems give <player> <trader|upgrader> [amount]");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (cmd.getName().equalsIgnoreCase("ability"))
            return args.length == 1 ? List.of("1", "2", "3") : List.of();
        boolean admin = sender.hasPermission(ADMIN);
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("trust", "untrust"));
            if (admin) options.addAll(List.of("set", "give"));
        } else if (args.length == 2) {
            return null; // player names
        } else if (args.length == 3 && admin && args[0].equalsIgnoreCase("set")) {
            for (Gem g : Gem.values()) options.add(g.name().toLowerCase(Locale.ROOT));
        } else if (args.length == 3 && admin && args[0].equalsIgnoreCase("give")) {
            options.addAll(List.of("trader", "upgrader"));
        }
        options.removeIf(o -> !o.startsWith(args[args.length - 1].toLowerCase(Locale.ROOT)));
        return options;
    }
}
