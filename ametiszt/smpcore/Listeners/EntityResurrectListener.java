package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Utils;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityResurrectEvent;

public class EntityResurrectListener implements Listener {
   @EventHandler
   public void onResurrect(EntityResurrectEvent event) {
      if (Utils.disabledItem.contains(Material.TOTEM_OF_UNDYING)) {
         event.setCancelled(true);
      }

   }
}
