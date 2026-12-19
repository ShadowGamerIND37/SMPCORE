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
         ItemStack item = new ItemStack(iconFor(path));
         ItemMeta meta = item.getItemMeta();
         String name = path.substring(path.lastIndexOf('.') + 1).replace('_', ' ').replace('-', ' ');
         meta.setDisplayName((enabled ? "§a[ON] " : "§c[OFF] ") + name);
         meta.setLore(java.util.List.of("§7Setting: §f" + path,
            enabled ? "§aEnabled" : "§cDisabled", "§eClick to " + (enabled ? "disable" : "enable")));
         item.setItemMeta(meta);
         inventory.setItem(toggle.getKey(), item);
      }
      ItemStack info = new ItemStack(Material.BOOK);
      ItemMeta infoMeta = info.getItemMeta();
      infoMeta.setDisplayName("§6SMPCore settings");
      infoMeta.setLore(java.util.List.of("§7Each setting has its own icon.", "§aGreen = enabled  §cRed = disabled", "§7Click an icon to toggle; changes save immediately."));
      info.setItemMeta(infoMeta);
      inventory.setItem(4, info);
   }

   private static Material iconFor(String path) {
      return switch (path) {
         case "config.immortal_item" -> Material.NETHER_STAR;
         case "rules.pvp" -> Material.IRON_SWORD;
         case "rules.combat_system" -> Material.CLOCK;
         case "rules.ban_mace", "rules.mace_limit" -> Material.MACE;
         case "rules.ban_pearls" -> Material.ENDER_PEARL;
         case "rules.ban_crystal_pvp" -> Material.END_CRYSTAL;
         case "rules.ban_tier_2_potions" -> Material.POTION;
         case "rules.ban_netherite" -> Material.NETHERITE_INGOT;
         case "rules.ban_carts" -> Material.TNT_MINECART;
         case "rules.ban_bed_bombing" -> Material.RED_BED;
         case "rules.naked_protection" -> Material.LEATHER_CHESTPLATE;
         case "rules.afk_protection" -> Material.CLOCK;
         case "dimensions.allow_nether" -> Material.NETHERRACK;
         case "dimensions.allow_end" -> Material.END_STONE;
         case "altar_enabled" -> Material.LODESTONE;
         case "crafting.enable" -> Material.CRAFTING_TABLE;
         case "crafting.easy-golden-apple" -> Material.GOLDEN_APPLE;
         case "crafting.enchanted-golden-apple" -> Material.ENCHANTED_GOLDEN_APPLE;
         case "crafting.easy-anvil" -> Material.ANVIL;
         case "easy_recipes.easy_gaps" -> Material.GOLD_INGOT;
         case "easy_recipes.easy_cobwebs" -> Material.STRING;
         case "rules.hide_killer" -> Material.SKELETON_SKULL;
         case "rules.hide_killed" -> Material.PLAYER_HEAD;
         case "rules.ban_all_tipped_arrows" -> Material.TIPPED_ARROW;
         case "rules.ban_killing_villagers" -> Material.VILLAGER_SPAWN_EGG;
         case "rules.infinite_restock" -> Material.EMERALD;
         case "rules.cooldowns" -> Material.SHIELD;
         case "rules.drops" -> Material.HOPPER;
         case "rules.enchant_limit_bypass_items_with_custom_model_data" -> Material.ENCHANTED_BOOK;
         case "rules.string_dupers" -> Material.TRIPWIRE_HOOK;
         case "rules.clumps" -> Material.EXPERIENCE_BOTTLE;
         default -> Material.BOOK;
      };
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
