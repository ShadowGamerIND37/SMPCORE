package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Config;
import ametiszt.smpCore.Utils.Utils;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class InventoryClickListener implements Listener {
   @EventHandler
   public void onClick(InventoryClickEvent event) {
      Player player = (Player)event.getWhoClicked();
      if (!player.getGameMode().equals(GameMode.CREATIVE) || !Config.getBoolean("settings.bypass-restrictions-in-creative-mode", true)) {
         ItemStack item = event.getCurrentItem();
         ItemStack cursor = event.getCursor();
         ItemMeta cursorMeta = cursor.getItemMeta();
         if (item != null) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
               if (meta.hasEnchants()) {
                  event.setCurrentItem(Utils.enforceEnchantRules(item, item.getEnchantments()));
               }

               if (Utils.disabledItem.contains(item.getType())) {
                  event.setCancelled(true);
               }

               Utils.enforceItemRules(item, player);
               Utils.enforcePotionRules(item, player);
            }
         }

         if (cursorMeta != null) {
            if (Utils.disabledItem.contains(cursor.getType())) {
               event.setCancelled(true);
            }

            Utils.enforceItemRules(cursor, player);
            Utils.enforcePotionRules(cursor, player);
         }

      }
   }
}
