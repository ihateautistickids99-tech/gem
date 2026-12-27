package me.gems;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class Menus implements Listener {
    private static final int TRADER = 29, TIER = 31, UPGRADER = 33, CHOOSE = 22, BACK = 49;

    private static final class Menu implements InventoryHolder {
        final boolean chooser;
        Inventory inventory;
        Menu(boolean chooser) { this.chooser = chooser; }
        @Override public Inventory getInventory() { return inventory; }
    }

    private final GemsPlugin plugin;

    public Menus(GemsPlugin plugin) { this.plugin = plugin; }

    private Menu create(boolean chooser, int size, String title) {
        Menu menu = new Menu(chooser);
        menu.inventory = Bukkit.createInventory(menu, size, GemsPlugin.text(title, NamedTextColor.DARK_PURPLE));
        ItemStack pane = plugin.item(Material.GRAY_STAINED_GLASS_PANE,
                GemsPlugin.text(" ", NamedTextColor.GRAY), List.of(), null);
        for (int i = 0; i < size; i++) menu.inventory.setItem(i, pane);
        return menu;
    }

    private ItemStack button(Material type, String name, String hint) {
        return plugin.item(type, GemsPlugin.text(name, NamedTextColor.YELLOW),
                List.of(GemsPlugin.text(hint, NamedTextColor.GRAY)), null);
    }

    public void openMain(Player p) {
        boolean admin = p.hasPermission(GemsPlugin.ADMIN);
        Menu menu = create(false, admin ? 45 : 27, "Your Gem");
        Gem g = plugin.gem(p);
        menu.inventory.setItem(13, g == null
                ? button(Material.BARRIER, "No gem yet", "Ask an admin or use a trader")
                : plugin.gemIcon(g, plugin.tier(p), null));
        menu.inventory.setItem(4, button(Material.BOOK, "Controls",
                "Right-click: 1 | Sneak + right-click: 2 | Swap hands (F): 3"));
        if (admin) {
            menu.inventory.setItem(CHOOSE, button(Material.CHEST, "Choose a gem", "Browse all 34 gems"));
            menu.inventory.setItem(TRADER, plugin.trader());
            menu.inventory.setItem(TIER, button(Material.EXPERIENCE_BOTTLE, "Cycle tier",
                    "Change your tier: 1 → 2 → 3"));
            menu.inventory.setItem(UPGRADER, plugin.upgrader());
        }
        p.openInventory(menu.inventory);
    }

    private void openChooser(Player p) {
        Menu menu = create(true, 54, "Choose a Gem");
        Gem[] gems = Gem.values();
        for (int i = 0; i < gems.length; i++) menu.inventory.setItem(i, plugin.gemIcon(gems[i], 3, null));
        menu.inventory.setItem(BACK, button(Material.ARROW, "Back", "Return to your gem"));
        p.openInventory(menu.inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) return;
        if (!p.hasPermission(GemsPlugin.ADMIN)) return;
        int slot = e.getSlot();
        // inventories must not be opened or closed inside the click event itself
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (menu.chooser) {
                if (slot == BACK) openMain(p);
                else if (slot >= 0 && slot < Gem.values().length) {
                    Gem g = Gem.values()[slot];
                    plugin.setGem(p, g, plugin.gem(p) == null ? 1 : plugin.tier(p));
                    p.sendMessage("§aYou chose the " + g.display + " Gem.");
                    openMain(p);
                }
                return;
            }
            switch (slot) {
                case CHOOSE -> openChooser(p);
                case TRADER -> p.getInventory().addItem(plugin.trader());
                case UPGRADER -> p.getInventory().addItem(plugin.upgrader());
                case TIER -> {
                    Gem g = plugin.gem(p);
                    if (g != null) {
                        plugin.setGem(p, g, plugin.tier(p) % 3 + 1);
                        openMain(p);
                    }
                }
                default -> { }
            }
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }
}
