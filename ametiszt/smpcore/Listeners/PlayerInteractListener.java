package ametiszt.smpCore.Listeners;

import ametiszt.smpCore.Utils.Config;
import ametiszt.smpCore.Utils.Utils;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class PlayerInteractListener implements Listener {
   @EventHandler
   public void onInteract(PlayerInteractEvent event) {
      Block block = event.getClickedBlock();
      Player player = event.getPlayer();
      if (!player.getGameMode().equals(GameMode.CREATIVE) || !Config.getBoolean("settings.bypass-restrictions-in-creative-mode", true)) {
         ItemStack itemInHand = player.getInventory().getItemInMainHand();
         ItemStack itemInOffHand = player.getInventory().getItemInOffHand();
         Utils.enforceEnchantRules(itemInHand, itemInHand.getEnchantments());
         Utils.enforceEnchantRules(itemInOffHand, itemInHand.getEnchantments());
         Utils.enforcePotionRules(itemInHand, player);
         Utils.enforcePotionRules(itemInOffHand, player);
         if (Utils.disabledItem.contains(itemInHand.getType())) {
            event.setCancelled(true);
            Utils.enforceItemRules(itemInHand, player);
         }

         if (Utils.disabledItem.contains(itemInOffHand.getType())) {
            event.setCancelled(true);
            Utils.enforceItemRules(itemInOffHand, player);
         }

         if (Utils.itemLimits.containsKey(itemInHand.getType())) {
            Utils.enforceItemRules(itemInHand, player);
         }

         if (Utils.itemLimits.containsKey(itemInHand.getType())) {
            Utils.enforceItemRules(itemInOffHand, player);
         }

         if (block != null) {
            String world = block.getWorld().getName();
            Material material = block.getType();
            if (material == Material.RESPAWN_ANCHOR && Utils.isRespawnAnchorDisabledInWorld(world)) {
               block.breakNaturally();
               event.setCancelled(true);
            }

            if (material.toString().endsWith("_BED") && Utils.isBedDisabledInWorld(world)) {
               block.breakNaturally();
               event.setCancelled(true);
            }
         }

      }
   }
}
