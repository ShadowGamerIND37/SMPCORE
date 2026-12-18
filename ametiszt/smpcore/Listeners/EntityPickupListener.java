package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Config;
import ametiszt.smpCore.Utils.Utils;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

public class EntityPickupListener implements Listener {
   @EventHandler
   public void onPickUp(EntityPickupItemEvent event) {
      LivingEntity var3 = event.getEntity();
      if (var3 instanceof Player player) {
         if (!player.getGameMode().equals(GameMode.CREATIVE) || !Config.getBoolean("settings.bypass-restrictions-in-creative-mode", true)) {
            Item item = event.getItem();
            ItemStack itemStack = Utils.enforceEnchantRules(item.getItemStack(), item.getItemStack().getEnchantments());
            Material material = itemStack.getType();
            Location location = player.getLocation();
            Inventory inventory = player.getInventory();
            if (Utils.disabledItem.contains(material)) {
               event.setCancelled(true);
            } else if (Utils.itemLimits.containsKey(material)) {
               ItemStack cursor = player.getItemOnCursor();
               if (cursor.getType().equals(material)) {
                  location.getWorld().dropItem(location, cursor);
                  player.setItemOnCursor(new ItemStack(Material.AIR));
               }

               int amount = itemStack.getAmount();
               int total = 0;
               int max = (Integer)Utils.itemLimits.get(material);

               for(ItemStack content : inventory.getContents()) {
                  if (content != null && content.getType() == material) {
                     total += content.getAmount();
                  }
               }

               if (total >= max) {
                  event.setCancelled(true);
               } else {
                  int canTake = max - total;
                  if (amount > canTake) {
                     event.setCancelled(true);
                     itemStack.setAmount(canTake);
                     inventory.addItem(new ItemStack[]{itemStack});
                     itemStack.setAmount(amount - canTake);
                     item.setItemStack(itemStack);
                  }
               }
            }

            ItemMeta potionType = itemStack.getItemMeta();
            if (potionType instanceof PotionMeta) {
               PotionMeta potionMeta = (PotionMeta)potionType;
               PotionType var22 = potionMeta.getBasePotionType();
               if (Utils.disabledPotions.contains(var22)) {
                  inventory.remove(itemStack);
               } else if (Utils.potionLimits.containsKey(var22)) {
                  ItemStack cursor = player.getItemOnCursor();
                  if (cursor.getType().equals(material)) {
                     location.getWorld().dropItem(location, cursor);
                     player.setItemOnCursor(new ItemStack(Material.AIR));
                  }

                  int total = 0;
                  int max = (Integer)Utils.potionLimits.get(var22);

                  for(ItemStack content : inventory.getContents()) {
                     if (content != null) {
                        ItemMeta var18 = content.getItemMeta();
                        if (var18 instanceof PotionMeta) {
                           PotionMeta contentMeta = (PotionMeta)var18;
                           PotionType contentType = contentMeta.getBasePotionType();
                           if (contentType != null && contentType.equals(var22)) {
                              ++total;
                           }
                        }
                     }
                  }

                  if (total >= max) {
                     event.setCancelled(true);
                  }
               }

            }
         }
      }
   }
}
