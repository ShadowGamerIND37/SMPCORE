package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.SMPCore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/** Config-driven altar recipes; all altar state is persisted in config.yml. */
public final class AltarListener implements Listener {
   private record IngredientKey(Material material, int customModelData) {}

   private final Map<String, UUID> activeRituals = new HashMap<>();

   @EventHandler(ignoreCancelled = true)
   public void onAltarUse(PlayerInteractEvent event) {
      if (!SMPCore.getPlugin().getConfig().getBoolean("altar_enabled", true)) return;
      if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
      String blockType = SMPCore.getPlugin().getConfig().getString("altarSettings.blocktype", "LODESTONE");
      if (!event.getClickedBlock().getType().name().equalsIgnoreCase(blockType)) return;
      ConfigurationSection altars = SMPCore.getPlugin().getConfig().getConfigurationSection("altars");
      if (altars == null) return;
      Location clicked = event.getClickedBlock().getLocation();
      for (String id : altars.getKeys(false)) {
         ConfigurationSection altar = altars.getConfigurationSection(id);
         if (altar == null || !altar.getBoolean("enabled", true) || !matches(altar, clicked)) continue;
         event.setCancelled(true);
         craft(event.getPlayer(), id, altar, clicked);
         return;
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onAltarBreak(BlockBreakEvent event) {
      ConfigurationSection altars = SMPCore.getPlugin().getConfig().getConfigurationSection("altars");
      if (altars == null) return;
      Location broken = event.getBlock().getLocation();
      for (String id : altars.getKeys(false)) {
         ConfigurationSection altar = altars.getConfigurationSection(id);
         if (altar != null && matches(altar, broken)) {
            altar.set("location", null);
            SMPCore.getPlugin().saveConfig();
            event.getPlayer().sendMessage("§eAltar '" + id + "' was unregistered because its block was broken.");
         }
      }
   }

   private void craft(Player player, String id, ConfigurationSection altar, Location altarLocation) {
      List<Map<?, ?>> ingredients = altar.getMapList("recipe.ingredients");
      if (ingredients.isEmpty()) {
         player.sendMessage("§cThis altar has no ingredients configured.");
         return;
      }
      String key = id + "@" + locationString(altarLocation);
      if (activeRituals.containsKey(key)) {
         player.sendMessage("§cA ritual is already in progress at this altar.");
         return;
      }

      Map<IngredientKey, Integer> needs = new HashMap<>();
      for (Map<?, ?> ingredient : ingredients) {
         Object rawMaterial = ingredient.get("material");
         if (rawMaterial == null) continue;
         Material material = Material.matchMaterial(rawMaterial.toString());
         int amount = ingredient.get("amount") instanceof Number number ? number.intValue() : 1;
         int modelData = ingredient.get("custom_model_data") instanceof Number number ? number.intValue() : 0;
         if (material == null || amount < 1 || modelData < 0) continue;
         needs.merge(new IngredientKey(material, modelData), amount, Integer::sum);
      }
      if (needs.isEmpty()) {
         player.sendMessage("§cThe altar recipe is invalid.");
         return;
      }
      if (!hasIngredients(player, needs)) return;
      ItemStack reward = altar.getItemStack("reward");
      if (reward == null || reward.getType().isAir()) {
         player.sendMessage("§cThis altar has no reward configured.");
         return;
      }

      int duration = Math.max(0, Math.min(3600, SMPCore.getPlugin().getConfig().getInt("config.ritual_duration", 60)));
      if (duration == 0) {
         finishCraft(player, altar, altarLocation, needs, reward);
         return;
      }
      activeRituals.put(key, player.getUniqueId());
      player.sendMessage("§eThe ritual has begun. Stay near the altar for " + duration + " seconds.");
      player.playSound(altarLocation, Sound.BLOCK_BEACON_ACTIVATE, 0.8F, 1.0F);
      Bukkit.getScheduler().runTaskLater(SMPCore.getPlugin(), () -> {
         activeRituals.remove(key, player.getUniqueId());
         if (!player.isOnline()) return;
         if (!player.getWorld().equals(altarLocation.getWorld())
            || player.getLocation().distanceSquared(altarLocation.clone().add(0.5, 0.5, 0.5)) > 16) {
            player.sendMessage("§cThe ritual was interrupted because you moved away.");
            return;
         }
         ConfigurationSection currentAltar = SMPCore.getPlugin().getConfig().getConfigurationSection("altars." + id);
         if (currentAltar == null || !currentAltar.getBoolean("enabled", true) || !matches(currentAltar, altarLocation)) {
            player.sendMessage("§cThe ritual was interrupted because the altar is no longer available.");
            return;
         }
         if (!hasIngredients(player, needs)) return;
         finishCraft(player, currentAltar, altarLocation, needs, reward);
      }, duration * 20L);
   }

   private static boolean hasIngredients(Player player, Map<IngredientKey, Integer> needs) {
      for (Map.Entry<IngredientKey, Integer> required : needs.entrySet()) {
         IngredientKey key = required.getKey();
         if (count(player, key) < required.getValue()) {
            player.sendMessage("§cYou need " + required.getValue() + " " + key.material().name().toLowerCase().replace('_', ' ')
               + (key.customModelData() > 0 ? " (custom model data " + key.customModelData() + ")" : "") + ".");
            return false;
         }
      }
      return true;
   }

   private static void finishCraft(Player player, ConfigurationSection altar, Location altarLocation,
                                   Map<IngredientKey, Integer> needs, ItemStack reward) {
      if (altar.getBoolean("consume_materials", true)) {
         needs.forEach((key, amount) -> remove(player, key, amount));
      }
      var overflow = player.getInventory().addItem(reward.clone());
      overflow.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
      String message = altar.getString("message", "§f§l<player> §6crafted §e§l<item>§6!")
         .replace("<player>", player.getName()).replace("<item>", displayName(reward))
         .replace("<world>", player.getWorld().getName()).replace("<location>", locationString(altarLocation));
      Bukkit.broadcastMessage(message);
      player.getWorld().spawnParticle(Particle.END_ROD, altarLocation.clone().add(0.5, 1.0, 0.5), 24, 0.5, 0.6, 0.5, 0.02);
      player.playSound(altarLocation, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
   }

   private static boolean matches(ConfigurationSection altar, Location location) {
      String world = altar.getString("location.world");
      if (world == null || !world.equals(location.getWorld().getName())) return false;
      return altar.getInt("location.x") == location.getBlockX()
         && altar.getInt("location.y") == location.getBlockY()
         && altar.getInt("location.z") == location.getBlockZ();
   }

   private static int count(Player player, IngredientKey key) {
      int total = 0;
      for (ItemStack item : player.getInventory().getStorageContents()) {
         if (matchesIngredient(item, key)) total += item.getAmount();
      }
      return total;
   }

   private static void remove(Player player, IngredientKey key, int amount) {
      for (int slot = 0; slot < player.getInventory().getStorageContents().length && amount > 0; slot++) {
         ItemStack item = player.getInventory().getItem(slot);
         if (!matchesIngredient(item, key)) continue;
         int removed = Math.min(amount, item.getAmount());
         item.setAmount(item.getAmount() - removed);
         amount -= removed;
         if (item.getAmount() <= 0) player.getInventory().setItem(slot, null);
      }
   }

   private static boolean matchesIngredient(ItemStack item, IngredientKey key) {
      if (item == null || item.getType() != key.material()) return false;
      if (key.customModelData() == 0) return true;
      return item.hasItemMeta() && item.getItemMeta().hasCustomModelData()
         && item.getItemMeta().getCustomModelData() == key.customModelData();
   }

   private static String locationString(Location location) {
      return location.getWorld().getName() + ", " + location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
   }

   private static String displayName(ItemStack item) {
      return item.hasItemMeta() && item.getItemMeta().hasDisplayName()
         ? item.getItemMeta().getDisplayName() : item.getType().name().toLowerCase().replace('_', ' ');
   }
}
