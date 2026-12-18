package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Utils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.inventory.ItemStack;

public class ExplosionListener implements Listener {
   @EventHandler
   public void onExplosionPrime(ExplosionPrimeEvent event) {
      Entity entity = event.getEntity();
      String world = entity.getWorld().getName();
      Location location = entity.getLocation();
      switch (event.getEntityType()) {
         case TNT_MINECART:
            event.setCancelled(Utils.isCartDisabledInWorld(world));
            entity.remove();
            location.getWorld().dropItem(location, new ItemStack(Material.TNT_MINECART));
            break;
         case END_CRYSTAL:
            event.setCancelled(Utils.isCrystalDisabledInWorld(world));
            entity.remove();
            location.getWorld().dropItem(location, new ItemStack(Material.END_CRYSTAL));
      }

   }
}
