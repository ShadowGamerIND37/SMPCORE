package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.SMPCore;
import ametiszt.smpCore.Utils.Config;
import ametiszt.smpCore.Utils.Messages;
import ametiszt.smpCore.Utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.inventory.ItemStack;

public class CraftItemListener implements Listener {
   @EventHandler
   public void onCraft(CraftItemEvent event) {
      ItemStack item = event.getRecipe().getResult();
      Material material = item.getType();
      Player player = (Player)event.getWhoClicked();
      if (!player.getGameMode().equals(GameMode.CREATIVE) || !Config.getBoolean("settings.bypass-restrictions-in-creative-mode", true)) {
         if (Utils.disabledItem.contains(material)) {
            event.setCancelled(true);
         } else if (Utils.itemLimits.containsKey(material)) {
            Bukkit.getScheduler().runTaskLater(SMPCore.getPlugin(), () -> Utils.enforceItemRules(item, player), 1L);
         }

         if (material == Material.MACE && !event.isCancelled()
            && (Config.getBoolean("settings.one-mace.enable", false)
            || Config.getBoolean("rules.mace_limit", false))) {
            if (Config.getBoolean("settings.one-mace.crafted", false)) {
               player.sendMessage(Messages.getString("messages.already-crafted", "%prefix%§7The only mace has already been crafted."));
               event.setCancelled(true);
            } else {
               if (event.isShiftClick()) {
                  event.setCancelled(true);
                  return;
               }

               SMPCore.getPlugin().getConfig().set("settings.one-mace.crafted", true);
               SMPCore.getPlugin().saveConfig();
               String message = Messages.getString("messages.crafted", "%prefix%§7The only mace has been crafted by %player%");
               String title = Messages.getString("messages.title", "§c§lMace Crafted");
               String subtitle = Messages.getString("messages.subtitle", "§7%player% crafted the Mace");
               Sound sound = Sound.valueOf(Config.getString("settings.one-mace.craft-sound", "UI_TOAST_CHALLENGE_COMPLETE"));
               message = message.replace("%player%", player.getName());
               title = title.replace("%player%", player.getName());
               subtitle = subtitle.replace("%player%", player.getName());

               for(Player p : Bukkit.getOnlinePlayers()) {
                  p.sendMessage(message);
                  p.sendTitle(title, subtitle);
                  p.playSound(p, sound, 1.0F, 1.0F);
               }
            }
         }

      }
   }
}
