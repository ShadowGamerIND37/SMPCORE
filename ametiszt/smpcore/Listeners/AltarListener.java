package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.SMPCore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
   private final Map<String, Long> cooldowns = new HashMap<>();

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
      long now = System.currentTimeMillis();
      long cooldownMs = Math.max(0L, SMPCore.getPlugin().getConfig().getLong("config.ritual_duration", 60L)) * 1000L;
      Long last = cooldowns.get(key);
      if (last != null && now - last < cooldownMs) {
         player.sendMessage("§cThis altar is still recharging.");
         return;
      }

      Map<Material, Integer> needs = new HashMap<>();
      for (Map<?, ?> ingredient : ingredients) {
         Object rawMaterial = ingredient.get("material");
         if (rawMaterial == null) continue;
         Material material = Material.matchMaterial(rawMaterial.toString());
         int amount = ingredient.get("amount") instanceof Number number ? number.intValue() : 1;
         if (material == null || amount < 1) continue;
         needs.merge(material, amount, Integer::sum);
      }
      if (needs.isEmpty()) {
         player.sendMessage("§cThe altar recipe is invalid.");
         return;
      }
      for (Map.Entry<Material, Integer> required : needs.entrySet()) {
         if (count(player, required.getKey()) < required.getValue()) {
            player.sendMessage("§cYou need " + required.getValue() + " " + required.getKey().name().toLowerCase().replace('_', ' ') + ".");
            return;
         }
      }

      ItemStack reward = altar.getItemStack("reward");
      if (reward == null || reward.getType().isAir()) {
         player.sendMessage("§cThis altar has no reward configured.");
         return;
      }
      if (altar.getBoolean("consume_materials", true)) {
         needs.forEach((material, amount) -> remove(player, material, amount));
      }
      var overflow = player.getInventory().addItem(reward.clone());
      overflow.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
      cooldowns.put(key, now);
      String message = altar.getString("message", "§f§l<player> §6crafted §e§l<item>§6!")
         .replace("<player>", player.getName()).replace("<item>", displayName(reward))
         .replace("<world>", player.getWorld().getName()).replace("<location>", locationString(player.getLocation()));
      Bukkit.broadcastMessage(message);
      player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 24, 0.5, 0.6, 0.5, 0.02);
      player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F);
   }

   private static boolean matches(ConfigurationSection altar, Location location) {
      String world = altar.getString("location.world");
      if (world == null || !world.equals(location.getWorld().getName())) return false;
      return altar.getInt("location.x") == location.getBlockX()
         && altar.getInt("location.y") == location.getBlockY()
         && altar.getInt("location.z") == location.getBlockZ();
   }

   private static int count(Player player, Material material) {
      int total = 0;
      for (ItemStack item : player.getInventory().getStorageContents()) {
         if (item != null && item.getType() == material) total += item.getAmount();
      }
      return total;
   }

   private static void remove(Player player, Material material, int amount) {
      for (int slot = 0; slot < player.getInventory().getStorageContents().length && amount > 0; slot++) {
         ItemStack item = player.getInventory().getItem(slot);
         if (item == null || item.getType() != material) continue;
         int removed = Math.min(amount, item.getAmount());
         item.setAmount(item.getAmount() - removed);
         amount -= removed;
         if (item.getAmount() <= 0) player.getInventory().setItem(slot, null);
      }
   }

   private static String locationString(Location location) {
      return location.getWorld().getName() + ", " + location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
   }

   private static String displayName(ItemStack item) {
      return item.hasItemMeta() && item.getItemMeta().hasDisplayName()
         ? item.getItemMeta().getDisplayName() : item.getType().name().toLowerCase().replace('_', ' ');
   }
}
