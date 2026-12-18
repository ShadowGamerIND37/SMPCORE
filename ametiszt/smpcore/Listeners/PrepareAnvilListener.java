package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Utils;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;

public class PrepareAnvilListener implements Listener {
   @EventHandler
   public void onPrepareAnvil(PrepareAnvilEvent event) {
      ItemStack result = event.getResult();
      if (result != null) {
         event.setResult(Utils.enforceEnchantRules(result, result.getEnchantments()));
      }
   }
}
