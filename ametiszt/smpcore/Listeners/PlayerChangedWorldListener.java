package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Config;
import ametiszt.smpCore.Utils.Messages;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

public class PlayerChangedWorldListener implements Listener {
   @EventHandler
   public void onWorldChange(PlayerTeleportEvent event) {
      Player player = event.getPlayer();
      if (!player.getGameMode().equals(GameMode.CREATIVE) || !Config.getBoolean("settings.bypass-restrictions-in-creative-mode", true)) {
         String name = event.getTo().getWorld().getName();
         if (name.equalsIgnoreCase(Config.getString("settings.end-name", "world_the_end")) && Config.getBoolean("settings.disable-end", false)) {
            player.sendMessage(Messages.getString("messages.end-disabled", "%prefix%§7You can't enter the end dimension yet."));
            event.setCancelled(true);
         } else if (name.equalsIgnoreCase(Config.getString("settings.nether-name", "world_nether")) && Config.getBoolean("settings.disable-nether", false)) {
            player.sendMessage(Messages.getString("messages.nether-disabled", "%prefix%§7You can't enter the nether dimension yet."));
            event.setCancelled(true);
         }

      }
   }
}
