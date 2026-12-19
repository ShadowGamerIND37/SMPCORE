package ametiszt.smpCore.Commands;

import ametiszt.smpCore.SMPCore;
import ametiszt.smpCore.Utils.Messages;
import ametiszt.smpCore.Utils.Utils;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class SMPCoreCommand implements CommandExecutor, TabCompleter {
   @Override
   public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                            @NotNull String label, @NotNull String[] args) {
      if (!sender.hasPermission("smpcore.admin")) {
         sender.sendMessage(Messages.getString("messages.no-permission", "%prefix%§7You don't have permission."));
         return true;
      }

      if (args.length == 0) {
         sender.sendMessage("§6SMPCore §7commands: §e/" + label + " reload, /start, /stopgrace, /itemlimit, /banitem, /enchant, /sckit, /settings, /ritual, /worldtp, /vanish, /invsee, /endersee, /whitelistplus, /sbroadcast, /msg, /reply");
         return true;
      }

      if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
         JavaPlugin plugin = SMPCore.getPlugin();
         plugin.reloadConfig();
         Messages.loadMessages();
         Utils.loadEnchantLimits();
         Utils.loadDisabledEnchants();
         Utils.loadItemLimits();
         Utils.loadDisabledItems();
         Utils.loadCraftingRecipes();
         Utils.loadDisabledPotions();
         Utils.loadPotionLimits();
         sender.sendMessage(Messages.getString("messages.reload", "%prefix%§7Plugin successfully reloaded!"));
         Bukkit.getConsoleSender().sendMessage("§a[SMPCore] Plugin has been reloaded!");
         return true;
      }

      sender.sendMessage("§cUnknown subcommand. Use /" + label + " reload");
      return true;
   }

   @Override
   public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
      if (!sender.hasPermission("smpcore.admin") || args.length != 1) {
         return List.of();
      }
      return "reload".startsWith(args[0].toLowerCase()) ? List.of("reload") : List.of();
   }
}
