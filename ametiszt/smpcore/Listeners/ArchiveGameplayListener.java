package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.SMPCore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.scheduler.BukkitTask;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.projectiles.ProjectileSource;

/** Implements core grace-period and combat-tag behavior from the archive's gameplay settings. */
public final class ArchiveGameplayListener implements Listener {
   private static final Map<UUID, Long> COMBAT_UNTIL = new HashMap<>();
   private static final Map<UUID, BossBar> COMBAT_BARS = new HashMap<>();
   private static final Map<UUID, BukkitTask> COMBAT_BAR_TASKS = new HashMap<>();
   private static boolean graceActive;
   private static long graceGeneration;

   public static boolean isGraceActive() {
      return graceActive;
   }

   public static void resetState() {
      graceActive = false;
      graceGeneration++;
      COMBAT_UNTIL.clear();
      COMBAT_BAR_TASKS.values().forEach(BukkitTask::cancel);
      COMBAT_BAR_TASKS.clear();
      COMBAT_BARS.values().forEach(BossBar::removeAll);
      COMBAT_BARS.clear();
   }

   public static boolean startGrace() {
      if (graceActive) return false;
      graceActive = true;
      int minutes = Math.max(1, SMPCore.getPlugin().getConfig().getInt("config.grace_duration", 30));
      Bukkit.broadcastMessage("§aGrace period started for " + minutes + " minutes.");
      String startMessage = SMPCore.getPlugin().getConfig().getString("config.start_smp_message", "");
      String startTitle = SMPCore.getPlugin().getConfig().getString("config.start_smp_title", "§aGRACE");
      String startSubtitle = SMPCore.getPlugin().getConfig().getString("config.start_smp_subtitle", "§7Grace is active for %time% minutes").replace("%time%", Integer.toString(minutes));
      int startSteak = Math.max(0, SMPCore.getPlugin().getConfig().getInt("config.start_steak", 0));
      for (Player player : Bukkit.getOnlinePlayers()) {
         player.sendTitle(startTitle, startSubtitle, 10, 70, 20);
         if (!startMessage.isBlank()) player.sendMessage(startMessage.replace("%time%", Integer.toString(minutes)));
         if (startSteak > 0) {
            var overflow = player.getInventory().addItem(new org.bukkit.inventory.ItemStack(Material.COOKED_BEEF, startSteak));
            overflow.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
         }
      }
      double borderSize = SMPCore.getPlugin().getConfig().getDouble("config.start_border_size", 0.0);
      int borderSeconds = Math.max(0, SMPCore.getPlugin().getConfig().getInt("config.start_border_speed", 60));
      if (borderSize > 0) {
         Bukkit.getWorlds().forEach(world -> world.getWorldBorder().setSize(borderSize, borderSeconds));
      }
      for (String raw : SMPCore.getPlugin().getConfig().getStringList("config.start_commands")) {
         String configured = raw.replace("<sender>", "CONSOLE");
         if (configured.startsWith("/")) configured = configured.substring(1);
         Bukkit.dispatchCommand(Bukkit.getConsoleSender(), configured);
      }
      long generation = ++graceGeneration;
      Bukkit.getScheduler().runTaskLater(SMPCore.getPlugin(), () -> {
         if (graceActive && graceGeneration == generation) endGrace();
      }, minutes * 60L * 20L);
      return true;
   }

   public static boolean endGrace() {
      if (!graceActive) return false;
      graceActive = false;
      graceGeneration++;
      String message = SMPCore.getPlugin().getConfig().getString("config.grace_end_message", "");
      String title = SMPCore.getPlugin().getConfig().getString("config.grace_end_title", "§aGRACE IS OVER!");
      String subtitle = SMPCore.getPlugin().getConfig().getString("config.grace_end_subtitle", "§7PvP has been enabled");
      for (Player player : Bukkit.getOnlinePlayers()) {
         if (!message.isBlank()) player.sendMessage(message.replace("<player>", player.getName()));
         player.sendTitle(title, subtitle, 10, 70, 20);
      }
      return true;
   }

   @EventHandler(ignoreCancelled = true)
   public void onDamage(EntityDamageEvent event) {
      if (!(event.getEntity() instanceof Player victim)) return;
      if (graceActive && inCombatWorld(victim)) {
         boolean playerDamage = event instanceof EntityDamageByEntityEvent byEntity && getPlayerDamager(byEntity.getDamager()) != null;
         boolean fullImmunity = SMPCore.getPlugin().getConfig().getBoolean("config.immunity_during_grace", true);
         if (playerDamage || fullImmunity) {
            event.setCancelled(true);
            return;
         }
      }

      if (event instanceof EntityDamageByEntityEvent byEntity) {
         Player attacker = getPlayerDamager(byEntity.getDamager());
         if (attacker == null || attacker.equals(victim)) return;
         if (!SMPCore.getPlugin().getConfig().getBoolean("rules.pvp", true)) {
            event.setCancelled(true);
            return;
         }
         if (!inCombatWorld(victim) || !SMPCore.getPlugin().getConfig().getBoolean("rules.combat_system", true)) return;
         int seconds = Math.max(0, SMPCore.getPlugin().getConfig().getInt("config.combat_tag_time", 30));
         long expiry = System.currentTimeMillis() + seconds * 1000L;
         COMBAT_UNTIL.put(victim.getUniqueId(), expiry);
         COMBAT_UNTIL.put(attacker.getUniqueId(), expiry);
         String tag = SMPCore.getPlugin().getConfig().getString("rules.combat_message", "§cYou are now in combat for §f§l<combat_time>");
         String rendered = tag.replace("<combat_time>", seconds + "s");
         presentCombatTag(attacker, rendered, seconds);
         presentCombatTag(victim, rendered, seconds);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onCombatCommand(PlayerCommandPreprocessEvent event) {
      Long expires = COMBAT_UNTIL.get(event.getPlayer().getUniqueId());
      if (expires == null || expires <= System.currentTimeMillis()) return;
      List<String> allowed = SMPCore.getPlugin().getConfig().getStringList("config.whitelisted_commands");
      if (allowed.isEmpty()) return;
      String commandLine = event.getMessage().substring(1).trim();
      if (commandLine.isEmpty()) return;
      String root = commandLine.split("\\s+", 2)[0].toLowerCase(java.util.Locale.ROOT);
      int namespace = root.indexOf(':');
      if (namespace >= 0) root = root.substring(namespace + 1);
      String commandRoot = root;
      boolean permitted = allowed.stream().map(String::trim).map(value -> value.startsWith("/") ? value.substring(1) : value)
         .map(value -> value.toLowerCase(java.util.Locale.ROOT)).anyMatch(value -> value.equals(commandRoot));
      if (!permitted) {
         event.setCancelled(true);
         event.getPlayer().sendMessage("§cYou cannot use commands while in combat.");
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      Player player = event.getPlayer();
      clearCombatDisplay(player.getUniqueId());
      Long expiry = COMBAT_UNTIL.remove(player.getUniqueId());
      if (expiry == null || expiry <= System.currentTimeMillis()) return;
      String mode = SMPCore.getPlugin().getConfig().getString("config.combat_log_mode", "ANNOUNCE");
      if ("KILL".equalsIgnoreCase(mode)) {
         event.getPlayer().setHealth(0.0);
      } else {
         Bukkit.broadcastMessage("§c" + event.getPlayer().getName() + " logged out while in combat.");
      }
   }

   private static void presentCombatTag(Player player, String message, int seconds) {
      var config = SMPCore.getPlugin().getConfig();
      String mode = config.getString("config.combat_display", "CHAT").toUpperCase(java.util.Locale.ROOT);
      switch (mode) {
         case "NONE" -> { }
         case "ACTIONBAR" -> player.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(message));
         case "WEAPON_COOLDOWN" -> {
            Material held = player.getInventory().getItemInMainHand().getType();
            if (!held.isAir()) player.setCooldown(held, Math.max(1, seconds) * 20);
         }
         case "BOSSBAR" -> showCombatBossBar(player, message, seconds);
         default -> player.sendMessage(message);
      }
   }

   private static void showCombatBossBar(Player player, String message, int seconds) {
      UUID id = player.getUniqueId();
      BossBar bar = COMBAT_BARS.computeIfAbsent(id, ignored -> Bukkit.createBossBar(message, BarColor.RED, BarStyle.SOLID));
      bar.setTitle(message);
      if (!bar.getPlayers().contains(player)) bar.addPlayer(player);
      BukkitTask previous = COMBAT_BAR_TASKS.remove(id);
      if (previous != null) previous.cancel();
      COMBAT_BAR_TASKS.put(id, Bukkit.getScheduler().runTaskTimer(SMPCore.getPlugin(), () -> {
         Long expires = COMBAT_UNTIL.get(id);
         long remaining = expires == null ? 0 : expires - System.currentTimeMillis();
         if (remaining <= 0 || !player.isOnline()) {
            clearCombatDisplay(id);
            return;
         }
         int maxSeconds = Math.max(1, SMPCore.getPlugin().getConfig().getInt("config.combat_tag_time", seconds));
         bar.setProgress(Math.max(0.0, Math.min(1.0, remaining / (maxSeconds * 1000.0))));
         String template = SMPCore.getPlugin().getConfig().getString("rules.combat_message", "§cIn combat: <combat_time>");
         bar.setTitle(template.replace("<combat_time>", Math.max(1, (int) Math.ceil(remaining / 1000.0)) + "s"));
      }, 0L, 20L));
   }

   private static void clearCombatDisplay(UUID id) {
      BukkitTask task = COMBAT_BAR_TASKS.remove(id);
      if (task != null) task.cancel();
      BossBar bar = COMBAT_BARS.remove(id);
      if (bar != null) bar.removeAll();
   }

   private static Player getPlayerDamager(Entity entity) {
      if (entity instanceof Player player) return player;
      if (entity instanceof Projectile projectile) {
         ProjectileSource shooter = projectile.getShooter();
         if (shooter instanceof Player player) return player;
      }
      return null;
   }

   private static boolean inCombatWorld(Player player) {
      List<String> worlds = SMPCore.getPlugin().getConfig().getStringList("combat_system_world");
      return worlds.isEmpty() || worlds.contains("ALL") || worlds.contains(player.getWorld().getName());
   }
}
