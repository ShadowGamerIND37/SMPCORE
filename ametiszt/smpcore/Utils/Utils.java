package ametiszt.smpCore.Utils;

import ametiszt.smpCore.SMPCore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

public class Utils {
   public static HashMap<Enchantment, Integer> enchantLimits = new HashMap();
   public static Set<Enchantment> disabledEnchants = new HashSet();
   public static HashMap<Material, Integer> itemLimits = new HashMap();
   public static Set<Material> disabledItem = new HashSet();
   public static HashMap<PotionType, Integer> potionLimits = new HashMap();
   public static Set<PotionType> disabledPotions = new HashSet();

   public static boolean isCrystalDisabledInWorld(String world) {
      return Config.getBoolean("worlds." + world + ".disable-end-crystals", false);
   }

   public static boolean isCartDisabledInWorld(String world) {
      return Config.getBoolean("worlds." + world + ".disable-tnt-carts", false);
   }

   public static boolean isRespawnAnchorDisabledInWorld(String world) {
      return Config.getBoolean("worlds." + world + ".disable-respawn-anchors", false);
   }

   public static boolean isBedDisabledInWorld(String world) {
      return Config.getBoolean("worlds." + world + ".disable-bed-explosions", false);
   }

   public static void loadEnchantLimits() {
      if (!Config.getBoolean("enchants.enchant-level-limits.enable", false)) {
         enchantLimits.clear();
      } else {
         ConfigurationSection section = Config.getConfigurationSection("enchants.enchant-level-limits.limits");

         for(String string : section.getKeys(false)) {
            Enchantment enchantment = Enchantment.getByName(string);
            if (enchantment == null) {
               Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Couldn't load enchantment limit: " + string).color(NamedTextColor.RED));
            } else {
               enchantLimits.put(enchantment, section.getInt(string));
               Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Enchantment limit loaded successfully: " + string).color(NamedTextColor.GREEN));
            }
         }

      }
      for (String legacyName : Set.of("SHARPNESS", "PROTECTION")) {
         String path = "rules." + legacyName.toLowerCase(java.util.Locale.ROOT);
         if (!SMPCore.getPlugin().getConfig().contains(path)) continue;
         Enchantment enchantment = Enchantment.getByName(legacyName);
         if (enchantment != null) {
            int configuredLimit = Math.max(0, SMPCore.getPlugin().getConfig().getInt(path));
            enchantLimits.merge(enchantment, configuredLimit, Math::min);
         }
      }
   }

   public static void loadDisabledEnchants() {
      if (!Config.getBoolean("enchants.disabled-enchants.enable", false)) {
         disabledEnchants.clear();
      } else {
         for(String string : Config.getStringList("enchants.disabled-enchants.enchants")) {
            Enchantment enchantment = Enchantment.getByName(string);
            if (enchantment == null) {
               Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Couldn't load disabled enchantment: " + string).color(NamedTextColor.RED));
            } else {
               disabledEnchants.add(enchantment);
               Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Disabled enchantment loaded successfully: " + string).color(NamedTextColor.GREEN));
            }
         }

      }
   }

   public static ItemStack enforceEnchantRules(ItemStack item, Map<Enchantment, Integer> enchants) {
      return enforceEnchantRules(item, enchants, false);
   }

   public static ItemStack enforceEnchantRules(ItemStack item, Map<Enchantment, Integer> enchants, boolean allowLimitBypass) {
      ItemMeta meta = item.getItemMeta();
      boolean bypassLimits = allowLimitBypass || (SMPCore.getPlugin().getConfig()
         .getBoolean("rules.enchant_limit_bypass_items_with_custom_model_data", true)
         && meta != null && meta.hasCustomModelData());

      for(Enchantment enchant : enchants.keySet()) {
         if (disabledEnchants.contains(enchant)) {
            meta.removeEnchant(enchant);
         } else if (!bypassLimits && enchantLimits.containsKey(enchant)) {
            int max = (Integer)enchantLimits.get(enchant);
            if (max < (Integer)enchants.get(enchant)) {
               meta.removeEnchant(enchant);
               meta.addEnchant(enchant, max, false);
            }
         }
      }

      item.setItemMeta(meta);
      return item;
   }

   public static void loadItemLimits() {
      if (!Config.getBoolean("items.item-amount-limits.enable", false)) {
         itemLimits.clear();
      } else {
         ConfigurationSection section = Config.getConfigurationSection("items.item-amount-limits.limits");

         for(String string : section.getKeys(false)) {
            Material material = Material.getMaterial(string);
            if (material == null) {
               Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Couldn't load item limit: " + string).color(NamedTextColor.RED));
            } else {
               itemLimits.put(material, section.getInt(string));
               Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Item limit loaded successfully: " + string).color(NamedTextColor.GREEN));
            }
         }

      }
   }

   public static void loadDisabledItems() {
      disabledItem.clear();
      Set<String> configuredItems = new HashSet<>();
      if (Config.getBoolean("items.disabled-items.enable", false)) {
         configuredItems.addAll(Config.getStringList("items.disabled-items.items"));
      }
      configuredItems.addAll(Config.getStringList("banned-items"));
      for (String string : configuredItems) {
         Material material = Material.getMaterial(string.toUpperCase(java.util.Locale.ROOT));
         if (material == null) {
            Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Couldn't load disabled item: " + string).color(NamedTextColor.RED));
         } else {
            disabledItem.add(material);
            Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Disabled item loaded successfully: " + string).color(NamedTextColor.GREEN));
         }
      }
   }

   public static void enforceInventoryItemLimits(Player player) {
      if (player.getGameMode() == org.bukkit.GameMode.CREATIVE
         && Config.getBoolean("settings.bypass-restrictions-in-creative-mode", true)) return;
      for (Material disabled : disabledItem) player.getInventory().remove(disabled);
      for (ItemStack content : player.getInventory().getStorageContents()) {
         if (content != null && itemLimits.containsKey(content.getType())) enforceItemRules(content, player);
      }
   }

   public static void enforceItemRules(ItemStack item, Player player) {
      Material material = item.getType();
      Inventory inventory = player.getInventory();
      if (disabledItem.contains(material)) {
         inventory.remove(material);
      } else if (itemLimits.containsKey(material)) {
         Location location = player.getLocation();
         int max = (Integer)itemLimits.get(material);
         int total = 0;

         for(ItemStack content : inventory.getContents()) {
            if (content != null && content.getType().equals(material)) {
               total += content.getAmount();
            }
         }

         if (total > max) {
            int toRemove = total - max;

            for(ItemStack content : inventory.getContents()) {
               if (content != null && content.getType() == material) {
                  int amount = content.getAmount();
                  if (amount <= toRemove) {
                     toRemove -= amount;
                     location.getWorld().dropItemNaturally(location, content.clone());
                     content.setAmount(0);
                  } else {
                     ItemStack toDrop = content.clone();
                     toDrop.setAmount(toRemove);
                     location.getWorld().dropItem(location, toDrop);
                     amount -= toRemove;
                     content.setAmount(amount);
                     toRemove = 0;
                  }
               }
            }
         }
      }

   }

   public static void loadPotionLimits() {
      if (!Config.getBoolean("potions.potion-amount-limits.enable", false)) {
         potionLimits.clear();
      } else {
         ConfigurationSection section = Config.getConfigurationSection("potions.potion-amount-limits.limits");

         for(String string : section.getKeys(false)) {
            PotionType potionType = PotionType.valueOf(string);
            potionLimits.put(potionType, section.getInt(string));
            Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Potion limit loaded successfully: " + string).color(NamedTextColor.GREEN));
         }

      }
   }

   public static void loadDisabledPotions() {
      if (!Config.getBoolean("potions.disabled-potions.enable", false)) {
         disabledPotions.clear();
      } else {
         for(String string : Config.getStringList("potions.disabled-potions.potions")) {
            PotionType potionType = PotionType.valueOf(string);
            disabledPotions.add(potionType);
            Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Disabled potion loaded successfully: " + string).color(NamedTextColor.GREEN));
         }

      }
   }

   public static void enforcePotionRules(ItemStack item, Player player) {
      ItemMeta var3 = item.getItemMeta();
      if (var3 instanceof PotionMeta potionMeta) {
         PotionType var15 = potionMeta.getBasePotionType();
         PlayerInventory inventory = player.getInventory();
         if (disabledPotions.contains(var15)) {
            inventory.remove(item);
         } else if (potionLimits.containsKey(var15)) {
            Location location = player.getLocation();
            int max = (Integer)potionLimits.get(var15);
            int total = 0;

            for(ItemStack content : inventory.getContents()) {
               if (content != null) {
                  ItemMeta var13 = content.getItemMeta();
                  if (var13 instanceof PotionMeta) {
                     PotionMeta contentMeta = (PotionMeta)var13;
                     PotionType contentType = contentMeta.getBasePotionType();
                     if (contentType != null && contentType.equals(var15)) {
                        ++total;
                     }
                  }
               }
            }

            if (total > max) {
               int toRemove = total - max;

               for(ItemStack content : inventory.getContents()) {
                  if (content != null) {
                     ItemMeta var14 = content.getItemMeta();
                     if (var14 instanceof PotionMeta) {
                        PotionMeta contentMeta = (PotionMeta)var14;
                        PotionType contentType = contentMeta.getBasePotionType();
                        if (contentType != null && contentType.equals(var15) && toRemove > 0) {
                           location.getWorld().dropItem(location, item);
                           content.setAmount(0);
                           --toRemove;
                        }
                     }
                  }
               }
            }
         }

      }
   }

   public static void loadCraftingRecipes() {
      NamespacedKey eGapKey = new NamespacedKey(SMPCore.getPlugin(), "e_gap");
      NamespacedKey easyGapKey = new NamespacedKey(SMPCore.getPlugin(), "easy_gap");
      NamespacedKey easyAnvilKey = new NamespacedKey(SMPCore.getPlugin(), "easy_anvil");
      NamespacedKey archiveGapKey = new NamespacedKey(SMPCore.getPlugin(), "archive_easy_gap");
      NamespacedKey easyCobwebKey = new NamespacedKey(SMPCore.getPlugin(), "easy_cobweb");
      Bukkit.removeRecipe(eGapKey);
      Bukkit.removeRecipe(easyGapKey);
      Bukkit.removeRecipe(easyAnvilKey);
      Bukkit.removeRecipe(archiveGapKey);
      Bukkit.removeRecipe(easyCobwebKey);
      if (Config.getBoolean("crafting.enable", false)) {
         if (Config.getBoolean("crafting.enchanted-golden-apple", false)) {
            ShapedRecipe eGap = new ShapedRecipe(eGapKey, new ItemStack(Material.ENCHANTED_GOLDEN_APPLE));
            eGap.shape(new String[]{"GGG", "GAG", "GGG"});
            eGap.setIngredient('G', Material.GOLD_BLOCK);
            eGap.setIngredient('A', Material.APPLE);
            Bukkit.addRecipe(eGap);
         }

         if (Config.getBoolean("crafting.easy-golden-apple", false)) {
            ShapedRecipe easyGap = new ShapedRecipe(easyGapKey, new ItemStack(Material.GOLDEN_APPLE));
            easyGap.shape(new String[]{" G ", "GAG", " G "});
            easyGap.setIngredient('G', Material.GOLD_INGOT);
            easyGap.setIngredient('A', Material.APPLE);
            Bukkit.addRecipe(easyGap);
         }

         if (Config.getBoolean("crafting.easy-anvil", false)) {
            ShapedRecipe easyAnvil = new ShapedRecipe(easyAnvilKey, new ItemStack(Material.ANVIL));
            easyAnvil.shape(new String[]{"III", " B ", "III"});
            easyAnvil.setIngredient('I', Material.IRON_INGOT);
            easyAnvil.setIngredient('B', Material.IRON_BLOCK);
            Bukkit.addRecipe(easyAnvil);
         }

      }

      if (Config.getBoolean("easy_recipes.easy_gaps", false)) {
         ShapedRecipe easyGap = new ShapedRecipe(archiveGapKey, new ItemStack(Material.GOLDEN_APPLE));
         easyGap.shape(" G ", "GAG", " G ");
         easyGap.setIngredient('G', Material.GOLD_INGOT);
         easyGap.setIngredient('A', Material.APPLE);
         Bukkit.addRecipe(easyGap);
      }

      if (Config.getBoolean("easy_recipes.easy_cobwebs", false)) {
         ShapedRecipe easyCobweb = new ShapedRecipe(easyCobwebKey, new ItemStack(Material.COBWEB));
         easyCobweb.shape("SSS", "SSS", "SSS");
         easyCobweb.setIngredient('S', Material.STRING);
         Bukkit.addRecipe(easyCobweb);
      }
   }
}
