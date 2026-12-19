package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.SMPCore;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

/** Readable ports of the archive's configurable world, crafting and combat rules. */
public final class ArchiveRuleListener implements Listener {
   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onCraft(CraftItemEvent event) {
      Material result = event.getRecipe().getResult().getType();
      if (result == Material.MACE && enabled("rules.ban_mace")) event.setCancelled(true);
      if (result == Material.ENDER_PEARL && enabled("rules.ban_pearls")) event.setCancelled(true);
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onInteract(PlayerInteractEvent event) {
      if (enabled("rules.ban_bed_bombing") && event.getClickedBlock() != null
         && event.getClickedBlock().getType().name().endsWith("_BED")
         && event.getClickedBlock().getWorld().getEnvironment() != org.bukkit.World.Environment.NORMAL) {
         event.setCancelled(true);
      }
      ItemStack held = event.getItem();
      if (held == null) return;
      Material item = held.getType();
      if ((item == Material.END_CRYSTAL && enabled("rules.ban_crystal_pvp"))
         || (item == Material.ENDER_PEARL && enabled("rules.ban_pearls"))
         || (item == Material.MACE && enabled("rules.ban_mace"))) {
         event.setCancelled(true);
         event.getPlayer().sendMessage("§cThat item is disabled by the server.");
      }
      if (item == Material.TNT_MINECART && enabled("rules.ban_carts")) {
         event.setCancelled(true);
         event.getPlayer().sendMessage("§cTNT minecarts are disabled by the server.");
      }
      if (enabled("rules.ban_netherite") && item.name().startsWith("NETHERITE_")) {
         event.setCancelled(true);
         event.getPlayer().sendMessage("§cNetherite items are disabled by the server.");
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onInventoryClick(InventoryClickEvent event) {
      if (!(event.getWhoClicked() instanceof Player)) return;
      if (isBanned(event.getCurrentItem()) || isBanned(event.getCursor())) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onPickup(EntityPickupItemEvent event) {
      if (event.getEntity() instanceof Player && isBanned(event.getItem().getItemStack())) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onConsume(PlayerItemConsumeEvent event) {
      if (!enabled("rules.ban_tier_2_potions")) return;
      ItemStack item = event.getItem();
      if (!(item.getItemMeta() instanceof PotionMeta potionMeta)) return;
      PotionType type = potionMeta.getBasePotionType();
      if (type != null && type.name().startsWith("STRONG_")) {
         event.setCancelled(true);
         event.getPlayer().sendMessage("§cTier II potions are disabled by the server.");
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onPortal(PlayerPortalEvent event) {
      if (event.getTo() == null || event.getTo().getWorld() == null) return;
      switch (event.getTo().getWorld().getEnvironment()) {
         case NETHER -> {
            if (enabled("settings.disable-nether") || !SMPCore.getPlugin().getConfig().getBoolean("dimensions.allow_nether", true)) event.setCancelled(true);
         }
         case THE_END -> {
            if (enabled("settings.disable-end") || !SMPCore.getPlugin().getConfig().getBoolean("dimensions.allow_end", true)) event.setCancelled(true);
         }
         default -> { }
      }
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onPlayerDamage(EntityDamageByEntityEvent event) {
      if (!(event.getEntity() instanceof Player) || !(event.getDamager() instanceof Player)) return;
      double extra = SMPCore.getPlugin().getConfig().getDouble("rules.extra_damage", 0.0);
      if (extra > 0) event.setDamage(event.getDamage() + extra);
   }

   @EventHandler
   public void onPlayerDeath(PlayerDeathEvent event) {
      String configured = SMPCore.getPlugin().getConfig().getString("death_message");
      if (configured != null) {
         String killer = event.getEntity().getKiller() == null ? "" : event.getEntity().getKiller().getName();
         event.setDeathMessage(configured.replace("<victim>", event.getEntity().getName()).replace("<attacker>", killer));
      }
      if (enabled("rules.drops")) {
         Bukkit.getScheduler().runTask(SMPCore.getPlugin(), () -> event.getEntity().getWorld().getEntitiesByClass(Item.class).stream()
            .filter(item -> item.getTicksLived() < 2 && item.getLocation().distanceSquared(event.getEntity().getLocation()) < 16)
            .forEach(Item::setUnlimitedLifetime));
      }
   }

   @EventHandler
   public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
      String message = SMPCore.getPlugin().getConfig().getString("vanish_join_message", "");
      if (message != null && !message.isEmpty()) event.setJoinMessage(message.replace("<player>", event.getPlayer().getName()));
      playConfiguredSound(event.getPlayer(), "custom_join_sound", "custom_join_sound_pitch");
   }

   @EventHandler
   public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
      String message = SMPCore.getPlugin().getConfig().getString("vanish_leave_message", "");
      if (message != null && !message.isEmpty()) event.setQuitMessage(message.replace("<player>", event.getPlayer().getName()));
      playConfiguredSound(event.getPlayer(), "custom_leave_sound", "custom_leave_sound_pitch");
   }

   @EventHandler(ignoreCancelled = true)
   public void onMinecartPrime(org.bukkit.event.vehicle.VehicleDestroyEvent event) {
      Entity vehicle = event.getVehicle();
      if (vehicle instanceof TNTMinecart && enabled("rules.ban_carts")) event.setCancelled(true);
   }

   private static boolean isBanned(ItemStack stack) {
      if (stack == null || stack.getType().isAir()) return false;
      Material type = stack.getType();
      return enabled("rules.ban_netherite") && type.name().startsWith("NETHERITE_")
         || enabled("rules.ban_mace") && type == Material.MACE
         || enabled("rules.ban_pearls") && type == Material.ENDER_PEARL
         || enabled("rules.ban_crystal_pvp") && type == Material.END_CRYSTAL
         || enabled("rules.ban_carts") && type == Material.TNT_MINECART;
   }

   private static boolean enabled(String path) {
      return SMPCore.getPlugin().getConfig().getBoolean(path, false);
   }

   private static void playConfiguredSound(Player player, String soundPath, String pitchPath) {
      String value = SMPCore.getPlugin().getConfig().getString(soundPath, "");
      if (value == null || value.isBlank()) return;
      try {
         player.playSound(player.getLocation(), Sound.valueOf(value.toUpperCase(Locale.ROOT)), 1.0F,
            (float) SMPCore.getPlugin().getConfig().getDouble(pitchPath, 1.0));
      } catch (IllegalArgumentException ignored) {
         SMPCore.getPlugin().getLogger().warning("Invalid sound configured at " + soundPath + ": " + value);
      }
   }
}
