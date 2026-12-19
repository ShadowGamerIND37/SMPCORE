package ametiszt.smpCore.Utils;

import ametiszt.smpCore.SMPCore;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** A grouped, readable inventory UI for supported boolean settings. */
public final class SettingsMenu implements InventoryHolder, Listener {
   private static final Map<Integer, String> TOGGLES = new LinkedHashMap<>();

   static {
      // Gameplay and player rules
      TOGGLES.put(10, "rules.pvp");
      TOGGLES.put(11, "rules.combat_system");
      TOGGLES.put(12, "rules.naked_protection");
      TOGGLES.put(13, "rules.afk_protection");
      TOGGLES.put(14, "rules.cooldowns");
      TOGGLES.put(15, "rules.drops");
      TOGGLES.put(16, "config.immortal_item");

      // Restricted items and combat
      TOGGLES.put(19, "rules.ban_mace");
      TOGGLES.put(20, "rules.ban_pearls");
      TOGGLES.put(21, "rules.ban_crystal_pvp");
      TOGGLES.put(22, "rules.ban_tier_2_potions");
      TOGGLES.put(23, "rules.ban_netherite");
      TOGGLES.put(24, "rules.ban_carts");
      TOGGLES.put(25, "rules.ban_bed_bombing");

      // Villagers, crafting exploits, and item behavior
      TOGGLES.put(28, "rules.ban_killing_villagers");
      TOGGLES.put(29, "rules.infinite_restock");
      TOGGLES.put(30, "rules.string_dupers");
      TOGGLES.put(31, "rules.clumps");
      TOGGLES.put(32, "rules.ban_all_tipped_arrows");
      TOGGLES.put(33, "rules.enchant_limit_bypass_items_with_custom_model_data");
      TOGGLES.put(34, "rules.mace_limit");

      // World rules, altars, and custom recipes
      TOGGLES.put(37, "dimensions.allow_nether");
      TOGGLES.put(38, "dimensions.allow_end");
      TOGGLES.put(39, "altar_enabled");
      TOGGLES.put(40, "crafting.enable");
      TOGGLES.put(41, "crafting.easy-golden-apple");
      TOGGLES.put(42, "crafting.enchanted-golden-apple");
      TOGGLES.put(43, "crafting.easy-anvil");

      // Additional recipes and death-message options
      TOGGLES.put(46, "easy_recipes.easy_gaps");
      TOGGLES.put(47, "easy_recipes.easy_cobwebs");
      TOGGLES.put(48, "rules.hide_killer");
      TOGGLES.put(49, "rules.hide_killed");
   }

   private final Inventory inventory;

   public SettingsMenu() {
      this.inventory = Bukkit.createInventory(this, 54, "§0§lSMPCORE §8» §6§lSETTINGS");
      fill();
   }

   public static void open(Player player) {
      player.openInventory(new SettingsMenu().getInventory());
   }

   private void fill() {
      fillBackground();
      ItemStack info = new ItemStack(Material.BOOK);
      ItemMeta infoMeta = info.getItemMeta();
      infoMeta.setDisplayName("§6§lSMPCORE SETTINGS");
      infoMeta.setLore(List.of(
         "§7Gameplay  §8•  §7Restrictions  §8•  §7World & crafting",
         "§a[ON] §7means enabled; §c[OFF] §7means disabled.",
         "§7Select an icon to toggle. Changes save immediately."));
      info.setItemMeta(infoMeta);
      inventory.setItem(4, info);
      inventory.setItem(1, labelItem(Material.PLAYER_HEAD, "§b§lPLAYERS", "§7PvP, AFK and protection rules"));
      inventory.setItem(2, labelItem(Material.IRON_SWORD, "§c§lCOMBAT", "§7Tags, cooldowns and drops"));
      inventory.setItem(6, labelItem(Material.NETHERITE_INGOT, "§e§lRESTRICTIONS", "§7Item and exploit bans"));
      inventory.setItem(7, labelItem(Material.CRAFTING_TABLE, "§d§lWORLD / CRAFTING", "§7Dimensions, altars and recipes"));

      var config = SMPCore.getPlugin().getConfig();
      for (Map.Entry<Integer, String> toggle : TOGGLES.entrySet()) {
         String path = toggle.getValue();
         boolean enabled = config.getBoolean(path, false);
         ItemStack item = new ItemStack(iconFor(path));
         ItemMeta meta = item.getItemMeta();
         meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
         if (enabled) meta.addEnchant(Enchantment.UNBREAKING, 1, true);
         meta.setDisplayName((enabled ? "§a§l[ON] " : "§c§l[OFF] ") + displayName(path));
         meta.setLore(List.of(
            "§7" + description(path),
            "§8Config: §7" + path,
            enabled ? "§aEnabled" : "§cDisabled",
            "§eClick to " + (enabled ? "disable" : "enable")));
         item.setItemMeta(meta);
         inventory.setItem(toggle.getKey(), item);
      }
   }

   private void fillBackground() {
      ItemStack border = namedItem(Material.BLACK_STAINED_GLASS_PANE, "§r");
      ItemStack filler = namedItem(Material.GRAY_STAINED_GLASS_PANE, "§r");
      for (int slot = 0; slot < 54; slot++) {
         int row = slot / 9;
         int column = slot % 9;
         if (row == 0 || column == 0 || column == 8) inventory.setItem(slot, border);
         else inventory.setItem(slot, filler);
      }
   }

   private static ItemStack namedItem(Material material, String name) {
      ItemStack item = new ItemStack(material);
      ItemMeta meta = item.getItemMeta();
      meta.setDisplayName(name);
      item.setItemMeta(meta);
      return item;
   }

   private static ItemStack labelItem(Material material, String title, String lore) {
      ItemStack item = namedItem(material, title);
      ItemMeta meta = item.getItemMeta();
      meta.setLore(List.of(lore));
      item.setItemMeta(meta);
      return item;
   }

   private static String displayName(String path) {
      return switch (path) {
         case "rules.pvp" -> "Player versus player";
         case "rules.combat_system" -> "Combat tagging";
         case "rules.naked_protection" -> "Naked-player protection";
         case "rules.afk_protection" -> "AFK protection";
         case "rules.drops" -> "Permanent death drops";
         case "config.immortal_item" -> "Permanent item drops";
         case "rules.ban_crystal_pvp" -> "Crystal PvP restriction";
         case "rules.ban_tier_2_potions" -> "Tier II potion ban";
         case "rules.ban_bed_bombing" -> "Bed bombing restriction";
         case "rules.ban_killing_villagers" -> "Villager protection";
         case "rules.infinite_restock" -> "Infinite villager restock";
         case "rules.string_dupers" -> "Tripwire duper protection";
         case "rules.clumps" -> "Experience orb clumping";
         case "rules.ban_all_tipped_arrows" -> "Tipped arrow ban";
         case "rules.enchant_limit_bypass_items_with_custom_model_data" -> "Custom-model enchant bypass";
         case "rules.mace_limit" -> "One-time mace crafting";
         case "dimensions.allow_nether" -> "Allow Nether access";
         case "dimensions.allow_end" -> "Allow End access";
         case "altar_enabled" -> "Ritual altars";
         case "crafting.enable" -> "Custom recipes";
         case "crafting.easy-golden-apple" -> "Easy golden apple";
         case "crafting.enchanted-golden-apple" -> "Enchanted golden apple recipe";
         case "crafting.easy-anvil" -> "Easy anvil";
         case "easy_recipes.easy_gaps" -> "Easy golden apple recipe";
         case "easy_recipes.easy_cobwebs" -> "Easy cobweb recipe";
         case "rules.hide_killer" -> "Hide killer in death messages";
         case "rules.hide_killed" -> "Hide victim in death messages";
         default -> path.substring(path.lastIndexOf('.') + 1).replace('_', ' ').replace('-', ' ');
      };
   }

   private static String description(String path) {
      return switch (path) {
         case "rules.pvp" -> "Allow players to damage other players.";
         case "rules.combat_system" -> "Track combat and apply combat-logging rules.";
         case "rules.naked_protection" -> "Protect unarmored players until they attack.";
         case "rules.afk_protection" -> "Protect players who type afk in chat.";
         case "rules.cooldowns" -> "Apply the configured item cooldowns.";
         case "rules.drops" -> "Keep items dropped by player deaths from despawning.";
         case "config.immortal_item" -> "Keep all dropped items from despawning.";
         case "rules.ban_mace" -> "Prevent mace use and crafting.";
         case "rules.ban_pearls" -> "Prevent ender pearl use and crafting.";
         case "rules.ban_crystal_pvp" -> "Prevent end crystal PvP use.";
         case "rules.ban_tier_2_potions" -> "Block Tier II potions and their effects.";
         case "rules.ban_netherite" -> "Prevent use of netherite equipment.";
         case "rules.ban_carts" -> "Prevent TNT minecart use.";
         case "rules.ban_bed_bombing" -> "Prevent beds from exploding outside the Overworld.";
         case "rules.ban_killing_villagers" -> "Protect villagers from non-zombie damage.";
         case "rules.infinite_restock" -> "Reset villager trade uses after each trade.";
         case "rules.string_dupers" -> "Block pistons moving tripwire and hooks.";
         case "rules.clumps" -> "Merge nearby experience orbs.";
         case "rules.ban_all_tipped_arrows" -> "Block tipped arrow crafting, pickup, and firing.";
         case "rules.enchant_limit_bypass_items_with_custom_model_data" -> "Allow custom-model items past enchant caps.";
         case "rules.mace_limit" -> "Allow only one mace to be crafted server-wide.";
         case "dimensions.allow_nether" -> "Allow portal travel to the Nether.";
         case "dimensions.allow_end" -> "Allow portal travel to the End.";
         case "altar_enabled" -> "Allow configured ritual altars to be used.";
         case "crafting.enable" -> "Enable the plugin's custom recipes.";
         case "crafting.easy-golden-apple" -> "Enable the easy golden apple recipe.";
         case "crafting.enchanted-golden-apple" -> "Enable the enchanted golden apple recipe.";
         case "crafting.easy-anvil" -> "Enable the easy anvil recipe.";
         case "easy_recipes.easy_gaps" -> "Enable the alternate golden apple recipe.";
         case "easy_recipes.easy_cobwebs" -> "Craft cobwebs from string.";
         case "rules.hide_killer" -> "Replace killer names with ??? in death messages.";
         case "rules.hide_killed" -> "Replace victim names with ??? in death messages.";
         default -> "Toggle this server setting.";
      };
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
      var plugin = SMPCore.getPlugin();
      var config = plugin.getConfig();
      boolean enabled = !config.getBoolean(path, false);
      config.set(path, enabled);
      plugin.saveConfig();
      if (path.startsWith("crafting.") || path.startsWith("easy_recipes.")) Utils.loadCraftingRecipes();
      player.playSound(player.getLocation(), enabled ? org.bukkit.Sound.UI_BUTTON_CLICK : org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, enabled ? 1.25f : 0.8f);
      player.sendMessage("§6SMPCore §8» " + displayName(path) + " §7is now " + (enabled ? "§aON" : "§cOFF") + "§7.");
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
