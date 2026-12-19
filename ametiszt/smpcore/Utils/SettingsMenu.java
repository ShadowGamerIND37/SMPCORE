package ametiszt.smpCore.Utils;

import ametiszt.smpCore.SMPCore;
import java.util.LinkedHashMap;
import java.util.Map;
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
import org.bukkit.inventory.meta.ItemMeta;

/** Inventory UI for the most-used archive-compatible boolean rules. */
public final class SettingsMenu implements InventoryHolder, Listener {
   private static final Map<Integer, String> TOGGLES = new LinkedHashMap<>();
   static {
      TOGGLES.put(8, "config.immortal_item");
      TOGGLES.put(10, "rules.pvp");
      TOGGLES.put(11, "rules.combat_system");
      TOGGLES.put(12, "rules.ban_mace");
      TOGGLES.put(13, "rules.ban_pearls");
      TOGGLES.put(14, "rules.ban_crystal_pvp");
      TOGGLES.put(15, "rules.ban_tier_2_potions");
      TOGGLES.put(16, "rules.ban_netherite");
      TOGGLES.put(19, "rules.ban_carts");
      TOGGLES.put(20, "rules.ban_bed_bombing");
      TOGGLES.put(21, "rules.naked_protection");
      TOGGLES.put(22, "rules.afk_protection");
      TOGGLES.put(23, "dimensions.allow_nether");
      TOGGLES.put(24, "dimensions.allow_end");
      TOGGLES.put(25, "altar_enabled");
      TOGGLES.put(28, "crafting.enable");
      TOGGLES.put(29, "crafting.easy-golden-apple");
      TOGGLES.put(30, "crafting.enchanted-golden-apple");
      TOGGLES.put(31, "crafting.easy-anvil");
      TOGGLES.put(32, "easy_recipes.easy_gaps");
      TOGGLES.put(33, "easy_recipes.easy_cobwebs");
      TOGGLES.put(34, "rules.hide_killer");
      TOGGLES.put(35, "rules.hide_killed");
      TOGGLES.put(36, "rules.ban_all_tipped_arrows");
      TOGGLES.put(37, "rules.ban_killing_villagers");
      TOGGLES.put(38, "rules.mace_limit");
      TOGGLES.put(39, "rules.infinite_restock");
      TOGGLES.put(40, "rules.cooldowns");
      TOGGLES.put(41, "rules.drops");
      TOGGLES.put(42, "rules.enchant_limit_bypass_items_with_custom_model_data");
      TOGGLES.put(43, "rules.string_dupers");
      TOGGLES.put(44, "rules.clumps");
   }

   private final Inventory inventory;

   public SettingsMenu() {
      this.inventory = Bukkit.createInventory(this, 45, "SMPCore Settings");
      fill();
   }

   public static void open(Player player) {
      player.openInventory(new SettingsMenu().getInventory());
   }

   private void fill() {
      var config = SMPCore.getPlugin().getConfig();
      for (Map.Entry<Integer, String> toggle : TOGGLES.entrySet()) {
         String path = toggle.getValue();
         boolean enabled = config.getBoolean(path, false);
         ItemStack item = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
         ItemMeta meta = item.getItemMeta();
         String name = path.substring(path.lastIndexOf('.') + 1).replace('_', ' ').replace('-', ' ');
         meta.setDisplayName((enabled ? "§a" : "§c") + name);
         meta.setLore(java.util.List.of("§7Setting: §f" + path, "§eClick to " + (enabled ? "disable" : "enable")));
         item.setItemMeta(meta);
         inventory.setItem(toggle.getKey(), item);
      }
      ItemStack info = new ItemStack(Material.BOOK);
      ItemMeta infoMeta = info.getItemMeta();
      infoMeta.setDisplayName("§6SMPCore settings");
      infoMeta.setLore(java.util.List.of("§7Click a dye to toggle a rule.", "§7Changes save immediately."));
      info.setItemMeta(infoMeta);
      inventory.setItem(4, info);
   }

   @EventHandler
   public void onClick(InventoryClickEvent event) {
      if (!(event.getInventory().getHolder() instanceof SettingsMenu menu)) return;
      event.setCancelled(true);
      if (!(event.getWhoClicked() instanceof Player player)) return;
      String path = TOGGLES.get(event.getRawSlot());
      if (path == null || event.getRawSlot() >= event.getView().getTopInventory().getSize()) return;
      var config = SMPCore.getPlugin().getConfig();
      config.set(path, !config.getBoolean(path, false));
      SMPCore.getPlugin().saveConfig();
      Utils.loadCraftingRecipes();
      open(player);
   }

   @EventHandler
   public void onDrag(InventoryDragEvent event) {
      if (event.getInventory().getHolder() instanceof SettingsMenu) event.setCancelled(true);
   }

   @Override
   public Inventory getInventory() {
      return inventory;
   }
}
