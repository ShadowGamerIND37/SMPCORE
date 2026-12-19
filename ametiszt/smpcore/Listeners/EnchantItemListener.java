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
      var meta = event.getItem().getItemMeta();
      boolean bypassLimits = ametiszt.smpCore.SMPCore.getPlugin().getConfig()
         .getBoolean("rules.enchant_limit_bypass_items_with_custom_model_data", true)
         && meta != null && meta.hasCustomModelData();

      for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
         Enchantment enchant = entry.getKey();
         if (Utils.disabledEnchants.contains(enchant)) {
            entry.setValue(0);
         } else if (!bypassLimits && Utils.enchantLimits.containsKey(enchant)) {
            int max = Utils.enchantLimits.get(enchant);
            if (max < entry.getValue()) {
               entry.setValue(max);
            }
         }
      }
      enchants.entrySet().removeIf(entry -> entry.getValue() <= 0);

   }
}
