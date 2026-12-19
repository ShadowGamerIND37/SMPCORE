package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.SMPCore;
import ametiszt.smpCore.Utils.Utils;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import io.papermc.paper.event.player.PlayerItemCooldownEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

/** Readable ports of the archive's configurable world, crafting and combat rules. */
public final class ArchiveRuleListener implements Listener {
   private static final List<PendingDeathDrop> PENDING_DEATH_DROPS = new ArrayList<>();

   private static final class PendingDeathDrop {
      private final org.bukkit.Location location;
      private final ItemStack stack;
      private int remaining;

      private PendingDeathDrop(org.bukkit.Location location, ItemStack stack) {
         this.location = location.clone();
         this.stack = stack.clone();
         this.remaining = stack.getAmount();
      }
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onCraft(CraftItemEvent event) {
      if (isBanned(event.getRecipe().getResult())) event.setCancelled(true);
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
   public void onProjectileLaunch(ProjectileLaunchEvent event) {
      if (!(event.getEntity() instanceof Arrow arrow)) return;
      PotionType baseType = arrow.getBasePotionType();
      boolean banned = enabled("rules.ban_all_tipped_arrows") && (baseType != null || !arrow.getCustomEffects().isEmpty());
      boolean strongPotion = enabled("rules.ban_tier_2_potions") && baseType != null && baseType.name().startsWith("STRONG_");
      if (strongPotion || banned || isTippedPotionBanned(baseType == null ? null : baseType.name(),
         arrow.getCustomEffects().stream().map(effect -> effect.getType().getKey().getKey()).toList())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onLingeringPotionApply(AreaEffectCloudApplyEvent event) {
      if (!enabled("rules.ban_tier_2_potions")) return;
      PotionType type = event.getEntity().getBasePotionType();
      if (type != null && type.name().startsWith("STRONG_")) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onPotionSplash(PotionSplashEvent event) {
      if (enabled("rules.ban_tier_2_potions") && isStrongPotion(event.getPotion().getItem())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onPistonExtend(BlockPistonExtendEvent event) {
      if (enabled("rules.string_dupers") && event.getBlocks().stream().anyMatch(ArchiveRuleListener::isTripwireBlock)) {
         event.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onPistonRetract(BlockPistonRetractEvent event) {
      if (enabled("rules.string_dupers") && event.getBlocks().stream().anyMatch(ArchiveRuleListener::isTripwireBlock)) {
         event.setCancelled(true);
      }
   }

   private static boolean isTripwireBlock(org.bukkit.block.Block block) {
      Material material = block.getType();
      return material == Material.TRIPWIRE || material == Material.TRIPWIRE_HOOK;
   }

   @EventHandler(ignoreCancelled = true)
   public void onInventoryClick(InventoryClickEvent event) {
      if (!(event.getWhoClicked() instanceof Player)) return;
      if (isDisabled(event.getCurrentItem()) || isDisabled(event.getCursor())) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onInventoryDrag(InventoryDragEvent event) {
      if (event.getNewItems().values().stream().anyMatch(ArchiveRuleListener::isDisabled)) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onBrew(BrewEvent event) {
      if (event.getResults().stream().anyMatch(stack ->
         (enabled("rules.ban_tier_2_potions") && isStrongPotion(stack)) || isDisabledPotion(stack))) {
         event.setCancelled(true);
      }
   }

   private static boolean isDisabledPotion(ItemStack stack) {
      if (stack == null || !(stack.getItemMeta() instanceof PotionMeta meta)) return false;
      PotionType type = meta.getBasePotionType();
      return type != null && Utils.disabledPotions.contains(type);
   }

   @EventHandler(ignoreCancelled = true)
   public void onSmelt(FurnaceSmeltEvent event) {
      if (isDisabled(event.getResult())) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onInventoryMove(InventoryMoveItemEvent event) {
      if (isDisabled(event.getItem())) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onDrop(PlayerDropItemEvent event) {
      if (isDisabled(event.getItemDrop().getItemStack())) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onVillagerTrade(InventoryClickEvent event) {
      if (!enabled("rules.infinite_restock") || event.getRawSlot() != 2
         || !(event.getView().getTopInventory() instanceof MerchantInventory inventory)
         || !(inventory.getMerchant() instanceof org.bukkit.entity.Villager villager)) return;
      Bukkit.getScheduler().runTask(SMPCore.getPlugin(), () -> {
         if (!villager.isValid()) return;
         List<MerchantRecipe> recipes = new ArrayList<>(villager.getRecipes());
         for (MerchantRecipe recipe : recipes) recipe.setUses(0);
         villager.setRecipes(recipes);
      });
   }

   @EventHandler(ignoreCancelled = true)
   public void onPickup(EntityPickupItemEvent event) {
      if (event.getEntity() instanceof Player && isDisabled(event.getItem().getItemStack())) event.setCancelled(true);
   }

   @EventHandler(ignoreCancelled = true)
   public void onConsume(PlayerItemConsumeEvent event) {
      ItemStack item = event.getItem();
      if (enabled("rules.ban_tier_2_potions") && isStrongPotion(item)) {
         event.setCancelled(true);
         event.getPlayer().sendMessage("§cTier II potions are disabled by the server.");
         return;
      }
      if (item.getType() == Material.GOLDEN_APPLE || item.getType() == Material.ENCHANTED_GOLDEN_APPLE) {
         applyGoldenHeadEffects(event.getPlayer(), item.getType());
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onBannedPotionEffect(EntityPotionEffectEvent event) {
      PotionEffect effect = event.getNewEffect();
      if (effect == null) return;
      List<String> banned = SMPCore.getPlugin().getConfig().getStringList("banned-effects");
      String key = effect.getType().getKey().getKey();
      if (banned.stream().anyMatch(value -> value.equalsIgnoreCase("ALL")
         || value.equalsIgnoreCase(key) || value.equalsIgnoreCase(effect.getType().getName()))) {
         event.setCancelled(true);
      }
   }

   @EventHandler
   public void onItemCooldown(PlayerItemCooldownEvent event) {
      var config = SMPCore.getPlugin().getConfig();
      if (!config.getBoolean("rules.cooldowns", false)) return;
      Material item = event.getType();
      if (item == Material.SHIELD) {
         int seconds = config.getInt("rules.shield_cooldown", 5);
         if (seconds != 5) event.setCooldown(Math.max(0, seconds) * 20);
      } else if (item == Material.ENDER_PEARL) {
         int seconds = config.getInt("rules.ender_pearl", 1);
         if (seconds != 1) event.setCooldown(Math.max(0, seconds) * 20);
      } else if (item == Material.WIND_CHARGE) {
         double seconds = config.getDouble("rules.wind_charge", 0.5);
         if (seconds != 0.5) event.setCooldown(Math.max(0, (int) (seconds * 20)));
      } else if (item == Material.TRIDENT) {
         int seconds = config.getInt("rules.trident", 0);
         if (seconds > 0) event.setCooldown(seconds * 20);
      } else if (item == Material.MACE) {
         int seconds = config.getInt("rules.mace", 0);
         if (seconds > 0) event.setCooldown(seconds * 20);
      }
   }

   private static void applyGoldenHeadEffects(Player player, Material consumed) {
      var config = SMPCore.getPlugin().getConfig();
      int configuredGapCooldown = config.getInt("rules.gap", 0);
      int cooldown = Math.max(0, config.getBoolean("rules.cooldowns", false) && configuredGapCooldown > 0
         ? configuredGapCooldown : config.getInt("goldenhead.cooldown", 10));
      if (cooldown > 0) Bukkit.getScheduler().runTaskLater(SMPCore.getPlugin(),
         () -> player.setCooldown(consumed, cooldown * 20), 1L);
      Bukkit.getScheduler().runTask(SMPCore.getPlugin(), () -> {
         addEffect(player, PotionEffectType.SPEED, config.getInt("goldenhead.speed_duration", 0), config.getInt("goldenhead.speed_amplifier", 0));
         addEffect(player, PotionEffectType.ABSORPTION, config.getInt("goldenhead.absorption_duration", 120), config.getInt("goldenhead.absorption_amplifier", 1));
         addEffect(player, PotionEffectType.REGENERATION, config.getInt("goldenhead.regeneration_duration", 10), config.getInt("goldenhead.regeneration_amplifier", 2));
      });
   }

   private static void addEffect(Player player, PotionEffectType type, int seconds, int amplifier) {
      if (seconds > 0 && amplifier > 0) player.addPotionEffect(new PotionEffect(type, seconds * 20, amplifier));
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
   public void onDamageLimiter(EntityDamageEvent event) {
      String key = null;
      if (event.getCause() == EntityDamageEvent.DamageCause.FALL) key = "rules.fall_damage_limiter";
      else if (event instanceof EntityDamageByEntityEvent byEntity) {
         Entity damager = byEntity.getDamager();
         if (damager instanceof EnderCrystal) key = "rules.crystal_damage_limiter";
         else if (damager.getType().name().contains("MINECART") && damager.getType().name().contains("TNT")) key = "rules.cart_damage_limiter";
         else if (damager instanceof TNTPrimed) key = "rules.tnt_damage_limiter";
         else if (damager instanceof Arrow) key = "rules.arrow_damage_limiter";
         else if (damager instanceof Player player
            && player.getInventory().getItemInMainHand().getType() == Material.MACE) key = "rules.mace_damage_limiter";
      }
      if (key == null) return;
      double maximum = SMPCore.getPlugin().getConfig().getDouble(key, 0.0);
      if (maximum > 0) event.setDamage(Math.min(event.getDamage(), maximum));
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onVillagerDamage(EntityDamageEvent event) {
      if (!enabled("rules.ban_killing_villagers") || !(event.getEntity() instanceof org.bukkit.entity.Villager)) return;
      if (event instanceof EntityDamageByEntityEvent byEntity) {
         Entity damager = byEntity.getDamager();
         if (damager instanceof org.bukkit.entity.Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            damager = shooter;
         }
         if (damager instanceof org.bukkit.entity.Zombie) return;
      }
      event.setCancelled(true);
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
      Player victim = event.getEntity();
      Player killerPlayer = victim.getKiller();
      String killer = killerPlayer == null ? "" : killerPlayer.getName();
      if (configured != null) {
         event.setDeathMessage(configured.replace("<victim>", victim.getName()).replace("<attacker>", killer));
      } else if (event.getDeathMessage() != null) {
         String death = event.getDeathMessage();
         if (enabled("rules.hide_killed")) death = death.replace(victim.getName(), "???");
         if (killerPlayer != null && enabled("rules.hide_killer")) death = death.replace(killerPlayer.getName(), "???");
         event.setDeathMessage(death);
      }
      playDeathSound(victim);
      if (enabled("rules.drops")) {
         List<PendingDeathDrop> pending = event.getDrops().stream()
            .filter(stack -> stack != null && !stack.getType().isAir())
            .map(stack -> new PendingDeathDrop(victim.getLocation(), stack)).toList();
         PENDING_DEATH_DROPS.addAll(pending);
         Bukkit.getScheduler().runTaskLater(SMPCore.getPlugin(), () -> PENDING_DEATH_DROPS.removeAll(pending), 2L);
      }
   }

   @EventHandler
   public void onExperienceOrbSpawn(EntitySpawnEvent event) {
      if (!enabled("rules.clumps") || !(event.getEntity() instanceof ExperienceOrb orb)) return;
      Bukkit.getScheduler().runTask(SMPCore.getPlugin(), () -> {
         if (!orb.isValid()) return;
         double radius = Math.max(0.25, SMPCore.getPlugin().getConfig().getDouble("rules.clump_radius", 1.0));
         long total = orb.getExperience();
         for (Entity entity : orb.getWorld().getNearbyEntities(orb.getLocation(), radius, radius, radius)) {
            if (!(entity instanceof ExperienceOrb nearby) || nearby.equals(orb) || !nearby.isValid()) continue;
            total += nearby.getExperience();
            nearby.remove();
         }
         orb.setExperience((int) Math.min(Integer.MAX_VALUE, total));
      });
   }

   @EventHandler(ignoreCancelled = true)
   public void onDeathDropSpawn(ItemSpawnEvent event) {
      Item spawned = event.getEntity();
      if (SMPCore.getPlugin().getConfig().getBoolean("config.immortal_item", false)) {
         spawned.setUnlimitedLifetime(true);
      }
      Iterator<PendingDeathDrop> iterator = PENDING_DEATH_DROPS.iterator();
      while (iterator.hasNext()) {
         PendingDeathDrop pending = iterator.next();
         if (!pending.location.getWorld().equals(spawned.getWorld())
            || pending.location.distanceSquared(spawned.getLocation()) > 16
            || !pending.stack.isSimilar(spawned.getItemStack())) continue;
         spawned.setUnlimitedLifetime(true);
         pending.remaining -= spawned.getItemStack().getAmount();
         if (pending.remaining <= 0) iterator.remove();
         return;
      }
   }

   private static void playDeathSound(Player player) {
      var config = SMPCore.getPlugin().getConfig();
      String configured = config.getString("rules.death_sound", config.getString("death_sound", ""));
      if (configured == null || configured.isBlank()) return;
      try {
         Sound sound = parseSound(configured);
         float pitch = (float) config.getDouble("rules.death_sound_pitch", config.getDouble("death_sound_pitch", 1.0));
         player.getWorld().playSound(player.getLocation(), sound, 1.0F, pitch);
      } catch (IllegalArgumentException exception) {
         SMPCore.getPlugin().getLogger().warning("Invalid death_sound setting: " + configured);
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

   private static boolean isStrongPotion(ItemStack stack) {
      if (stack == null || !(stack.getItemMeta() instanceof PotionMeta meta)) return false;
      PotionType type = meta.getBasePotionType();
      return type != null && type.name().startsWith("STRONG_");
   }

   private static boolean isTippedPotionBanned(String baseType, List<String> customEffects) {
      List<String> banned = SMPCore.getPlugin().getConfig().getStringList("banned-tipped");
      if (banned.stream().anyMatch(value -> value.equalsIgnoreCase("ALL"))) return true;
      if (baseType != null && banned.stream().anyMatch(value -> value.equalsIgnoreCase(baseType))) return true;
      return customEffects.stream().anyMatch(effect -> banned.stream().anyMatch(value -> value.equalsIgnoreCase(effect)));
   }

   private static boolean isDisabled(ItemStack stack) {
      return isBanned(stack) || (stack != null && !stack.getType().isAir() && Utils.disabledItem.contains(stack.getType()));
   }

   private static boolean isBanned(ItemStack stack) {
      if (stack == null || stack.getType().isAir()) return false;
      Material type = stack.getType();
      if (type == Material.TIPPED_ARROW) {
         if (enabled("rules.ban_all_tipped_arrows")) return true;
         if (stack.getItemMeta() instanceof PotionMeta meta) {
            PotionType baseType = meta.getBasePotionType();
            if (isTippedPotionBanned(baseType == null ? null : baseType.name(),
               meta.getCustomEffects().stream().map(effect -> effect.getType().getKey().getKey()).toList())) return true;
         }
      }
      return enabled("rules.ban_netherite") && type.name().startsWith("NETHERITE_")
         || enabled("rules.ban_mace") && type == Material.MACE
         || enabled("rules.ban_pearls") && type == Material.ENDER_PEARL
         || enabled("rules.ban_crystal_pvp") && type == Material.END_CRYSTAL
         || enabled("rules.ban_carts") && type == Material.TNT_MINECART;
   }

   private static boolean enabled(String path) {
      return SMPCore.getPlugin().getConfig().getBoolean(path, false);
   }

   private static Sound parseSound(String configured) {
      String name = configured;
      int namespace = name.indexOf(':');
      if (namespace >= 0) name = name.substring(namespace + 1);
      return Sound.valueOf(name.replace('.', '_').toUpperCase(Locale.ROOT));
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
