package ametiszt.smpCore.Commands;

import ametiszt.smpCore.SMPCore;
import ametiszt.smpCore.Listeners.ArchiveGameplayListener;
import ametiszt.smpCore.Utils.Utils;
import ametiszt.smpCore.Utils.SettingsMenu;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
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
import org.bukkit.event.player.PlayerRespawnEvent;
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
      if (!event.getPlayer().hasPlayedBefore()) {
         Location customSpawn = readSpawn("custom_spawn");
         if (customSpawn != null) event.getPlayer().teleport(customSpawn);
      }
   }

   @EventHandler
   public void onPlayerRespawn(PlayerRespawnEvent event) {
      Location respawn = readSpawn("respawn_spawn");
      if (respawn != null) event.setRespawnLocation(respawn);
   }

   private static Location readSpawn(String path) {
      var config = SMPCore.getPlugin().getConfig();
      String worldName = config.getString(path + ".world");
      World world = worldName == null ? null : Bukkit.getWorld(worldName);
      if (world == null || !config.contains(path + ".x")) return null;
      return new Location(world, config.getDouble(path + ".x"), config.getDouble(path + ".y"),
         config.getDouble(path + ".z"), (float) config.getDouble(path + ".yaw"), (float) config.getDouble(path + ".pitch"));
   }

   @Override
   public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                            @NotNull String label, @NotNull String[] args) {
      String name = command.getName().toLowerCase(Locale.ROOT);
      switch (name) {
         case "itemlimit" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            if (args.length != 1) return usage(sender, "/itemlimit <maximum> (hold the item)");
            Material item = player.getInventory().getItemInMainHand().getType();
            if (item.isAir()) {
               sender.sendMessage("§cHold an item first.");
               return true;
            }
            try {
               int limit = Integer.parseInt(args[0]);
               if (limit < 0) return usage(sender, "limit must be zero or greater");
               if (limit == 0) Utils.itemLimits.remove(item);
               else Utils.itemLimits.put(item, limit);
               saveItemRules();
               sender.sendMessage("§a" + item + " item limit set to " + limit + ".");
            } catch (NumberFormatException exception) {
               return usage(sender, "/itemlimit <maximum>");
            }
            return true;
         }
         case "banitem" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            Material item = player.getInventory().getItemInMainHand().getType();
            if (item.isAir()) {
               sender.sendMessage("§cHold an item first.");
               return true;
            }
            boolean disabled = !Utils.disabledItem.add(item);
            if (disabled) Utils.disabledItem.remove(item);
            saveItemRules();
            sender.sendMessage(disabled ? "§eUnbanned " + item + "." : "§cBanned " + item + ".");
            return true;
         }
         case "enchant" -> {
            if (!(sender instanceof Player)) return playerOnly(sender);
            if (args.length != 3) return usage(sender, "/enchant <player> <enchantment> <level>");
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
               sender.sendMessage("§cThat player is not online.");
               return true;
            }
            Enchantment enchantment = Enchantment.getByKey(NamespacedKey.minecraft(args[1].toLowerCase(Locale.ROOT)));
            if (enchantment == null) {
               sender.sendMessage("§cUnknown enchantment.");
               return true;
            }
            try {
               int level = Integer.parseInt(args[2]);
               if (level < 1 || level > 255) return usage(sender, "enchantment level must be between 1 and 255");
               ItemStack held = target.getInventory().getItemInMainHand();
               if (held.getType().isAir()) {
                  sender.sendMessage("§cThe target must hold an item.");
                  return true;
               }
               held.addUnsafeEnchantment(enchantment, level);
               sender.sendMessage("§aApplied " + enchantment.getKey().getKey() + " " + level + " to " + target.getName() + "'s held item.");
            } catch (NumberFormatException exception) {
               return usage(sender, "/enchant <player> <enchantment> <level>");
            }
            return true;
         }
         case "sckit" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            if (args.length != 2) return usage(sender, "/sckit <save|load|delete> <name>");
            String path = "archive-kits." + args[1].toLowerCase(Locale.ROOT);
            switch (args[0].toLowerCase(Locale.ROOT)) {
               case "save" -> {
                  SMPCore.getPlugin().getConfig().set(path + ".storage", java.util.Arrays.asList(player.getInventory().getStorageContents()));
                  SMPCore.getPlugin().getConfig().set(path + ".armor", java.util.Arrays.asList(player.getInventory().getArmorContents()));
                  SMPCore.getPlugin().getConfig().set(path + ".offhand", player.getInventory().getItemInOffHand());
                  SMPCore.getPlugin().saveConfig();
                  sender.sendMessage("§aKit saved: " + args[1]);
               }
               case "load" -> {
                  var config = SMPCore.getPlugin().getConfig();
                  if (!config.contains(path)) {
                     sender.sendMessage("§cThat kit does not exist.");
                     return true;
                  }
                  player.getInventory().setStorageContents(readItems(config.getList(path + ".storage"), 36));
                  player.getInventory().setArmorContents(readItems(config.getList(path + ".armor"), 4));
                  player.getInventory().setItemInOffHand(config.getItemStack(path + ".offhand", new ItemStack(Material.AIR)));
                  sender.sendMessage("§aKit loaded: " + args[1]);
               }
               case "delete" -> {
                  SMPCore.getPlugin().getConfig().set(path, null);
                  SMPCore.getPlugin().saveConfig();
                  sender.sendMessage("§aKit deleted: " + args[1]);
               }
               default -> { return usage(sender, "/sckit <save|load|delete> <name>"); }
            }
            return true;
         }
         case "settings" -> {
            if (args.length == 0 || (args.length == 1 && args[0].equalsIgnoreCase("menu"))) {
               if (sender instanceof Player player) SettingsMenu.open(player);
               else sender.sendMessage("SMPCore settings: grace=" + ArchiveGameplayListener.isGraceActive()
                  + ", item limits=" + Utils.itemLimits.size() + ", banned items=" + Utils.disabledItem.size());
               return true;
            }
            if (args.length != 2 || !Set.of("settings.disable-end", "settings.disable-nether", "settings.one-mace.enable").contains(args[0])) {
               return usage(sender, "/settings [settings.disable-end|settings.disable-nether|settings.one-mace.enable] <true|false>");
            }
            if (!args[1].equalsIgnoreCase("true") && !args[1].equalsIgnoreCase("false")) return usage(sender, "value must be true or false");
            SMPCore.getPlugin().getConfig().set(args[0], Boolean.parseBoolean(args[1]));
            SMPCore.getPlugin().saveConfig();
            sender.sendMessage("§aUpdated " + args[0] + " to " + args[1] + ".");
            return true;
         }
         case "start" -> {
            if (ArchiveGameplayListener.startGrace()) sender.sendMessage("§aGrace period is now active.");
            else sender.sendMessage("§eThe grace period is already active.");
            return true;
         }
         case "stopgrace" -> {
            if (ArchiveGameplayListener.endGrace()) sender.sendMessage("§aGrace period ended.");
            else sender.sendMessage("§eThe grace period is not active.");
            return true;
         }
         case "sbroadcast" -> {
            if (args.length == 0) return usage(sender, "/sbroadcast <message>");
            String message = String.join(" ", args);
            String format = SMPCore.getPlugin().getConfig().getString("rules.broadcast_message", "§6[SMPCore] §f<message>");
            Bukkit.broadcastMessage(format.replace("<message>", message));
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
            String base = name.equals("setcustomspawn") ? "custom_spawn" : "respawn_spawn";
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
            if (args.length != 1) return usage(sender, "/whitelistplus <start|stop>");
            if (args[0].equalsIgnoreCase("start")) {
               List<String> names = SMPCore.getPlugin().getConfig().getStringList("whitelist");
               if (names.isEmpty()) {
                  sender.sendMessage("§cAdd player names to the whitelist list in config.yml first.");
                  return true;
               }
               for (String playerName : names) Bukkit.getOfflinePlayer(playerName).setWhitelisted(true);
               Bukkit.setWhitelist(true);
               sender.sendMessage("§aThe configured whitelist is now active.");
            } else if (args[0].equalsIgnoreCase("stop")) {
               for (org.bukkit.OfflinePlayer player : Bukkit.getWhitelistedPlayers()) player.setWhitelisted(false);
               Bukkit.setWhitelist(false);
               sender.sendMessage("§eThe whitelist has been cleared and disabled.");
            } else {
               return usage(sender, "/whitelistplus <start|stop>");
            }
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
      if (name.equals("whitelistplus") && args.length == 1) return List.of("start", "stop");
      return List.of();
   }

   private static void saveItemRules() {
      var config = SMPCore.getPlugin().getConfig();
      config.set("items.item-amount-limits.enable", true);
      config.set("items.item-amount-limits.limits", null);
      for (var entry : Utils.itemLimits.entrySet()) {
         config.set("items.item-amount-limits.limits." + entry.getKey().name(), entry.getValue());
      }
      config.set("items.disabled-items.enable", true);
      List<String> banned = Utils.disabledItem.stream().map(Material::name).toList();
      config.set("items.disabled-items.items", banned);
      config.set("banned-items", banned);
      SMPCore.getPlugin().saveConfig();
   }

   private static ItemStack[] readItems(List<?> source, int size) {
      ItemStack[] contents = new ItemStack[size];
      for (int index = 0; index < Math.min(source == null ? 0 : source.size(), size); index++) {
         Object value = source.get(index);
         if (value instanceof ItemStack item) contents[index] = item;
      }
      return contents;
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
      var config = SMPCore.getPlugin().getConfig();
      String toSender = config.getString("rules.reply_message_format_sender", "§d[You -> <target>] §f<message>");
      String toReceiver = config.getString("rules.reply_message_format_receiver", "§d[<player> -> Me] §f<message>");
      recipient.sendMessage(toReceiver.replace("<player>", sender.getName()).replace("<message>", text));
      sender.sendMessage(toSender.replace("<target>", recipient.getName()).replace("<message>", text));
      LAST_TARGETS.put(recipient.getUniqueId(), sender instanceof Player player ? player.getUniqueId() : CONSOLE_ID);
      if (sender instanceof Player player) LAST_TARGETS.put(player.getUniqueId(), recipient.getUniqueId());
   }
}
