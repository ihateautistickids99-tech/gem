package me.gems;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;

public final class GemListener implements Listener {
    private final GemsPlugin plugin;

    public GemListener(GemsPlugin plugin) { this.plugin = plugin; }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (plugin.gem(p) != null) plugin.giveGemItem(p);
        else if (plugin.getConfig().getBoolean("random-gem-on-first-join", true)) {
            plugin.setGem(p, plugin.randomGem(null), 1);
            p.sendMessage("§aYou received the " + plugin.gem(p).display + " Gem! Type /gems.");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { plugin.abilities().forget(e.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(PlayerDeathEvent e) { e.getDrops().removeIf(plugin::isGemItem); }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Bukkit.getScheduler().runTask(plugin, () -> plugin.giveGemItem(e.getPlayer()));
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        if (plugin.isGemItem(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        ItemStack held = e.getItem();
        String tag = plugin.tagOf(held);
        if (tag == null) return;
        Action action = e.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();

        // let players still open chests, doors, etc. while holding these items
        if (action == Action.RIGHT_CLICK_BLOCK && !p.isSneaking() && usable(e)) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;

        switch (tag) {
            case "gem" -> plugin.use(p, p.isSneaking() ? 1 : 0);
            case "trader" -> {
                Gem old = plugin.gem(p);
                Gem next = plugin.randomGem(old);
                int tier = plugin.getConfig().getBoolean("trader-keeps-tier", true) ? plugin.tier(p) : 1;
                held.setAmount(held.getAmount() - 1);
                plugin.setGem(p, next, tier);
                p.sendMessage("§dYour gem is now the " + next.display + " Gem!");
            }
            case "upgrader" -> {
                Gem g = plugin.gem(p);
                if (g == null) p.sendMessage("§cYou have no gem yet.");
                else if (plugin.tier(p) >= 3) p.sendMessage("§cYour gem is already tier 3.");
                else {
                    int tier = plugin.tier(p) + 1;
                    held.setAmount(held.getAmount() - 1);
                    plugin.setGem(p, g, tier);
                    p.sendMessage("§6Unlocked: " + g.abilities.get(tier - 1).name() + "!");
                }
            }
            default -> { }
        }
    }

    private boolean usable(PlayerInteractEvent e) {
        if (e.getClickedBlock() == null) return false;
        if (e.getClickedBlock().getState() instanceof InventoryHolder) return true;
        String n = e.getClickedBlock().getType().name();
        return n.endsWith("DOOR") || n.endsWith("BUTTON") || n.endsWith("LEVER") || n.endsWith("GATE")
                || n.endsWith("_TABLE") || n.endsWith("ANVIL") || n.endsWith("_BED");
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (plugin.isGemItem(p.getInventory().getItemInMainHand())) {
            e.setCancelled(true);
            plugin.use(p, 2);
        }
    }

    // Stop the gem leaving the player's inventory
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        ItemStack current = e.getCurrentItem();
        ItemStack cursor = e.getCursor();
        ItemStack other = null;
        if (e.getHotbarButton() >= 0) other = e.getWhoClicked().getInventory().getItem(e.getHotbarButton());
        if (e.getClick() == ClickType.SWAP_OFFHAND) other = e.getWhoClicked().getInventory().getItemInOffHand();
        boolean gem = plugin.isGemItem(current) || plugin.isGemItem(cursor) || plugin.isGemItem(other);
        if (!gem) return;
        boolean external = e.getView().getTopInventory().getType() != InventoryType.CRAFTING;
        if (external || bundle(current) || bundle(cursor)) e.setCancelled(true);
    }

    private boolean bundle(ItemStack s) { return s != null && s.getType().name().endsWith("BUNDLE"); }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        if (plugin.isGemItem(e.getOldCursor())
                && e.getView().getTopInventory().getType() != InventoryType.CRAFTING) e.setCancelled(true);
    }

    // Gems, traders and upgraders are never crafting ingredients
    @EventHandler
    public void onCraft(PrepareItemCraftEvent e) {
        if (Arrays.stream(e.getInventory().getMatrix()).anyMatch(i -> plugin.tagOf(i) != null))
            e.getInventory().setResult(new ItemStack(Material.AIR));
    }

    @EventHandler(ignoreCancelled = true)
    public void onUseOnEntity(PlayerInteractEntityEvent e) {
        ItemStack held = e.getPlayer().getInventory().getItem(e.getHand());
        if (plugin.isGemItem(held) && (e.getRightClicked() instanceof ItemFrame || e.getRightClicked() instanceof Allay))
            e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent e) {
        if (plugin.isGemItem(e.getPlayerItem())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || e.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        Gem g = plugin.gem(p);
        if (plugin.abilities().hasNoFall(p.getUniqueId()) || (g != null && g.passive != null && g.passive.noFall()))
            e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArrowDamage(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Arrow arrow && arrow.getScoreboardTags().contains("gemarrow")
                && arrow.getShooter() instanceof Player shooter && e.getEntity() instanceof Player victim
                && (shooter.equals(victim) || plugin.isTrusted(shooter, victim.getUniqueId())))
            e.setCancelled(true);
    }

    @EventHandler
    public void onArrowHit(ProjectileHitEvent e) {
        Projectile arrow = e.getEntity();
        if (arrow.getScoreboardTags().contains("gemarrow"))
            Bukkit.getScheduler().runTask(plugin, arrow::remove);
    }
}
