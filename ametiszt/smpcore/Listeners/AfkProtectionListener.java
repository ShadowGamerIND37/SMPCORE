package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.SMPCore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.projectiles.ProjectileSource;

/** Ports the AFK and naked-player protection settings without external packet hooks. */
public final class AfkProtectionListener implements Listener {
   private static final Map<UUID, Long> AFK_UNTIL = new HashMap<>();
   private static final Set<UUID> HAS_ATTACKED = new HashSet<>();

   @EventHandler
   public void onChat(AsyncPlayerChatEvent event) {
      if (!event.getMessage().trim().equalsIgnoreCase("afk")) return;
      Player player = event.getPlayer();
      Bukkit.getScheduler().runTask(SMPCore.getPlugin(), () -> {
         int seconds = Math.max(1, SMPCore.getPlugin().getConfig().getInt("config.afk_protection_time_command", 10));
         UUID id = player.getUniqueId();
         if (AFK_UNTIL.containsKey(id)) {
            AFK_UNTIL.remove(id);
            player.sendMessage("§eAFK mode disabled.");
         } else {
            AFK_UNTIL.put(id, System.currentTimeMillis() + seconds * 1000L);
            player.sendMessage("§eAFK protection enabled for " + seconds + " seconds. Move or type afk again to cancel.");
         }
      });
   }

   @EventHandler(ignoreCancelled = true)
   public void onMove(PlayerMoveEvent event) {
      if (event.getTo() == null || event.getFrom().distanceSquared(event.getTo()) < 0.01) return;
      if (AFK_UNTIL.remove(event.getPlayer().getUniqueId()) != null) {
         event.getPlayer().sendMessage("§eAFK mode disabled because you moved.");
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onDamage(EntityDamageByEntityEvent event) {
      if (!(event.getEntity() instanceof Player victim)) return;
      Player attacker = getPlayer(event.getDamager());
      if (attacker == null || attacker.equals(victim)) return;
      long now = System.currentTimeMillis();
      Long until = AFK_UNTIL.get(victim.getUniqueId());
      if (until != null) {
         if (until > now && SMPCore.getPlugin().getConfig().getBoolean("rules.afk_protection", false)) {
            event.setCancelled(true);
            attacker.sendMessage("§cThat player is AFK-protected.");
            return;
         }
         AFK_UNTIL.remove(victim.getUniqueId());
      }

      if (SMPCore.getPlugin().getConfig().getBoolean("rules.naked_protection", false)
         && !hasArmor(victim) && !HAS_ATTACKED.contains(victim.getUniqueId())) {
         event.setCancelled(true);
         attacker.sendMessage("§cThat player is protected until they attack someone.");
         return;
      }
      HAS_ATTACKED.add(attacker.getUniqueId());
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      UUID id = event.getPlayer().getUniqueId();
      AFK_UNTIL.remove(id);
      HAS_ATTACKED.remove(id);
   }

   private static boolean hasArmor(Player player) {
      for (var item : player.getInventory().getArmorContents()) {
         if (item != null && !item.getType().isAir()) return true;
      }
      return false;
   }

   private static Player getPlayer(Entity entity) {
      if (entity instanceof Player player) return player;
      if (entity instanceof Projectile projectile) {
         ProjectileSource shooter = projectile.getShooter();
         if (shooter instanceof Player player) return player;
      }
      return null;
   }
}
