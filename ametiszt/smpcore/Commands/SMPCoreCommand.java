package ametiszt.smpCore.Commands;

import ametiszt.smpCore.SMPCore;
import ametiszt.smpCore.Utils.Messages;
import ametiszt.smpCore.Utils.Utils;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

public class SMPCoreCommand implements CommandExecutor, TabCompleter {
   public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NonNull @NotNull String[] strings) {
      if (commandSender instanceof Player player) {
         if (!player.isOp()) {
            player.sendMessage(Messages.getString("messages.no-permission", "%prefix%§7You don't have permission."));
            return true;
         } else if (strings.length == 1 && strings[0].equalsIgnoreCase("reload")) {
            SMPCore.getPlugin().reloadConfig();
            Messages.loadMessages();
            Utils.loadEnchantLimits();
            Utils.loadDisabledEnchants();
            Utils.loadItemLimits();
            Utils.loadDisabledItems();
            Utils.loadCraftingRecipes();
            Utils.loadDisabledPotions();
            Utils.loadPotionLimits();
            player.sendMessage(Messages.getString("messages.reload", "%prefix%§7Plugin successfully reloaded!"));
            Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Plugin has been reloaded!").color(NamedTextColor.GREEN));
            return true;
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public @Nullable List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command command, @NotNull String s, @NonNull @NotNull String[] strings) {
      return List.of("reload");
   }
}
