package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Utils;
import java.util.Map;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;

public class EnchantItemListener implements Listener {
   @EventHandler
   public void onEnchant(EnchantItemEvent event) {
      Map<Enchantment, Integer> enchants = event.getEnchantsToAdd();

      for(Enchantment enchant : enchants.keySet()) {
         if (Utils.disabledEnchants.contains(enchant)) {
            enchants.remove(enchant);
         } else if (Utils.enchantLimits.containsKey(enchant)) {
            int max = (Integer)Utils.enchantLimits.get(enchant);
            if (max < (Integer)enchants.get(enchant)) {
               enchants.put(enchant, max);
            }
         }
      }

   }
}
