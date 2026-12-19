package ametiszt.smpCore.Commands;

import ametiszt.smpCore.SMPCore;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Clean implementations of the portable administrative/player utilities from the v3.5 archive. */
public final class ArchiveCommands implements CommandExecutor, TabCompleter, Listener {
   private static final Set<String> VANISHED = new HashSet<>();

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent event) {
      for (String vanishedId : VANISHED) {
         Player vanished = Bukkit.getPlayer(java.util.UUID.fromString(vanishedId));
         if (vanished == null) continue;
         if (!vanished.equals(event.getPlayer())) {
            event.getPlayer().hidePlayer(SMPCore.getPlugin(), vanished);
         } else {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
               if (!viewer.equals(vanished)) viewer.hidePlayer(SMPCore.getPlugin(), vanished);
            }
         }
      }
   }

   @Override
   public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                            @NotNull String label, @NotNull String[] args) {
      String name = command.getName().toLowerCase(Locale.ROOT);
      switch (name) {
         case "sbroadcast" -> {
            if (args.length == 0) return usage(sender, "/sbroadcast <message>");
            String message = String.join(" ", args);
            Bukkit.broadcastMessage("§6[SMPCore] §f" + message);
            return true;
         }
         case "msg" -> {
            if (args.length < 2) return usage(sender, "/msg <player> <message>");
            Player recipient = Bukkit.getPlayerExact(args[0]);
            if (recipient == null) {
               sender.sendMessage("§cThat player is not online.");
               return true;
            }
            sendPrivateMessage(sender, recipient, String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
            return true;
         }
         case "reply" -> {
            if (args.length == 0) return usage(sender, "/reply <message>");
            Player recipient = lastMessaged(sender);
            if (recipient == null || !recipient.isOnline()) {
               sender.sendMessage("§cYou have no recent player to reply to.");
               return true;
            }
            sendPrivateMessage(sender, recipient, String.join(" ", args));
            return true;
         }
         case "worldtp" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            if (args.length != 1) return usage(sender, "/worldtp <world>");
            World world = Bukkit.getWorld(args[0]);
            if (world == null) {
               sender.sendMessage("§cThat world is not loaded.");
               return true;
            }
            player.teleport(world.getSpawnLocation());
            sender.sendMessage("§aTeleported to " + world.getName() + ".");
            return true;
         }
         case "vanish" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            boolean hide = VANISHED.add(player.getUniqueId().toString());
            for (Player other : Bukkit.getOnlinePlayers()) {
               if (other.equals(player)) continue;
               if (hide) other.hidePlayer(SMPCore.getPlugin(), player);
               else other.showPlayer(SMPCore.getPlugin(), player);
            }
            sender.sendMessage(hide ? "§aYou are now vanished." : "§eYou are visible again.");
            return true;
         }
         case "invsee", "endersee" -> {
            if (!(sender instanceof Player viewer)) return playerOnly(sender);
            if (args.length != 1) return usage(sender, "/" + label + " <player>");
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
               sender.sendMessage("§cThat player is not online.");
               return true;
            }
            if (name.equals("invsee")) viewer.openInventory(target.getInventory());
            else viewer.openInventory(target.getEnderChest());
            return true;
         }
         case "setcustomspawn", "setrespawnspawn" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            Location location = player.getLocation();
            String base = name.equals("setcustomspawn") ? "archive-spawns.custom" : "archive-spawns.respawn";
            SMPCore.getPlugin().getConfig().set(base + ".world", location.getWorld().getName());
            SMPCore.getPlugin().getConfig().set(base + ".x", location.getX());
            SMPCore.getPlugin().getConfig().set(base + ".y", location.getY());
            SMPCore.getPlugin().getConfig().set(base + ".z", location.getZ());
            SMPCore.getPlugin().getConfig().set(base + ".yaw", location.getYaw());
            SMPCore.getPlugin().getConfig().set(base + ".pitch", location.getPitch());
            SMPCore.getPlugin().saveConfig();
            sender.sendMessage("§a" + (name.equals("setcustomspawn") ? "Custom" : "Respawn") + " spawn saved.");
            return true;
         }
         case "whitelistplus" -> {
            if (args.length != 2) return usage(sender, "/whitelistplus <add|remove> <player>");
            boolean add = args[0].equalsIgnoreCase("add");
            if (!add && !args[0].equalsIgnoreCase("remove")) return usage(sender, "/whitelistplus <add|remove> <player>");
            org.bukkit.OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            target.setWhitelisted(add);
            sender.sendMessage("§a" + (add ? "Added " : "Removed ") + target.getName() + (add ? " to" : " from") + " the whitelist.");
            return true;
         }
         default -> {
            sender.sendMessage("§cThis imported command is not implemented yet.");
            return true;
         }
      }
   }

   @Override
   public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
      String name = command.getName().toLowerCase(Locale.ROOT);
      if ((name.equals("invsee") || name.equals("endersee")) && args.length == 1) {
         return Bukkit.getOnlinePlayers().stream().map(Player::getName)
            .filter(player -> player.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
      }
      if (name.equals("worldtp") && args.length == 1) {
         return Bukkit.getWorlds().stream().map(World::getName)
            .filter(world -> world.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
      }
      if (name.equals("whitelistplus") && args.length == 1) return List.of("add", "remove");
      return List.of();
   }

   private static boolean usage(CommandSender sender, String text) {
      sender.sendMessage("§eUsage: " + text);
      return true;
   }

   private static boolean playerOnly(CommandSender sender) {
      sender.sendMessage("§cThis command can only be used by a player.");
      return true;
   }

   private static Player lastMessaged(CommandSender sender) {
      java.util.UUID id = sender instanceof Player player
         ? LAST_TARGETS.get(player.getUniqueId()) : LAST_TARGETS.get(CONSOLE_ID);
      return id == null ? null : Bukkit.getPlayer(id);
   }

   private static final java.util.UUID CONSOLE_ID = new java.util.UUID(0L, 0L);
   private static final java.util.Map<java.util.UUID, java.util.UUID> LAST_TARGETS = new java.util.HashMap<>();

   private static void sendPrivateMessage(CommandSender sender, Player recipient, String text) {
      recipient.sendMessage("§d[" + sender.getName() + " -> you] §f" + text);
      sender.sendMessage("§d[You -> " + recipient.getName() + "] §f" + text);
      LAST_TARGETS.put(recipient.getUniqueId(), sender instanceof Player player ? player.getUniqueId() : CONSOLE_ID);
      if (sender instanceof Player player) LAST_TARGETS.put(player.getUniqueId(), recipient.getUniqueId());
   }
}
