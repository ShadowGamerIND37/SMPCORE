package ametiszt.smpCore.Commands;

import ametiszt.smpCore.SMPCore;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Admin tools for creating and configuring the archive-compatible altar recipes. */
public final class RitualCommand implements CommandExecutor, TabCompleter {
   private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");

   @Override
   public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                            @NotNull String alias, @NotNull String[] args) {
      if (args.length == 0) {
         sender.sendMessage("§6Ritual altar commands: §e/ritual create <id>, /ritual reward <id>, /ritual ingredient <id> <material> <amount>, /ritual delete <id>, /ritual list");
         return true;
      }
      if (args[0].equalsIgnoreCase("list")) {
         ConfigurationSection altars = SMPCore.getPlugin().getConfig().getConfigurationSection("altars");
         sender.sendMessage(altars == null || altars.getKeys(false).isEmpty()
            ? "§eNo altars configured." : "§6Altars: §e" + String.join(", ", altars.getKeys(false)));
         return true;
      }
      if (args.length < 2 || !ID.matcher(args[1]).matches()) {
         sender.sendMessage("§cUsage: /ritual <create|reward|ingredient|delete|list> <id> [material] [amount]");
         return true;
      }
      String id = args[1].toLowerCase(Locale.ROOT);
      var config = SMPCore.getPlugin().getConfig();
      String path = "altars." + id;
      switch (args[0].toLowerCase(Locale.ROOT)) {
         case "create" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            Block block = player.getTargetBlockExact(6);
            if (block == null) {
               sender.sendMessage("§cLook at the altar base block (within 6 blocks) first.");
               return true;
            }
            String base = config.getString("altarSettings.blocktype", "LODESTONE");
            if (!block.getType().name().equalsIgnoreCase(base)) {
               sender.sendMessage("§cThe targeted block must be " + base + ".");
               return true;
            }
            config.set(path + ".name", id);
            config.set(path + ".enabled", true);
            config.set(path + ".consume_materials", true);
            config.set(path + ".location.world", block.getWorld().getName());
            config.set(path + ".location.x", block.getX());
            config.set(path + ".location.y", block.getY());
            config.set(path + ".location.z", block.getZ());
            config.set(path + ".recipe.ingredients", new ArrayList<>());
            config.set(path + ".message", "§f§l<player> §6crafted §e§l<item>§6!");
            SMPCore.getPlugin().saveConfig();
            sender.sendMessage("§aAltar '" + id + "' registered at " + block.getX() + ", " + block.getY() + ", " + block.getZ() + ".");
         }
         case "reward" -> {
            if (!(sender instanceof Player player)) return playerOnly(sender);
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item.getType().isAir()) {
               sender.sendMessage("§cHold the altar reward item in your main hand.");
               return true;
            }
            if (!config.contains(path)) {
               sender.sendMessage("§cCreate the altar first with /ritual create " + id + ".");
               return true;
            }
            config.set(path + ".reward", item.clone());
            SMPCore.getPlugin().saveConfig();
            sender.sendMessage("§aSaved the held item as altar '" + id + "' reward.");
         }
         case "ingredient" -> {
            if (args.length != 4 && args.length != 5) {
               sender.sendMessage("§cUsage: /ritual ingredient <id> <material> <amount> [custom_model_data]");
               return true;
            }
            if (!config.contains(path)) {
               sender.sendMessage("§cCreate the altar first with /ritual create " + id + ".");
               return true;
            }
            Material material = Material.matchMaterial(args[2]);
            int amount;
            int customModelData = 0;
            try {
               amount = Integer.parseInt(args[3]);
               if (args.length == 5) customModelData = Integer.parseInt(args[4]);
            } catch (NumberFormatException exception) {
               sender.sendMessage("§cAmount must be a positive whole number.");
               return true;
            }
            if (material == null || material.isAir() || amount < 1 || amount > 2304 || customModelData < 0) {
               sender.sendMessage("§cUse a valid item, an amount from 1 to 2304, and a non-negative custom model data value.");
               return true;
            }
            List<?> old = config.getList(path + ".recipe.ingredients", List.of());
            List<Object> ingredients = new ArrayList<>(old);
            ingredients.add(java.util.Map.of("material", material.name(), "amount", amount, "custom_model_data", customModelData));
            config.set(path + ".recipe.ingredients", ingredients);
            SMPCore.getPlugin().saveConfig();
            sender.sendMessage("§aAdded requirement: " + amount + " " + material.name()
               + (customModelData > 0 ? " with custom model data " + customModelData : "") + ".");
         }
         case "delete" -> {
            if (!config.contains(path)) {
               sender.sendMessage("§cNo altar exists with that id.");
               return true;
            }
            config.set(path, null);
            SMPCore.getPlugin().saveConfig();
            sender.sendMessage("§aDeleted altar '" + id + "'.");
         }
         default -> sender.sendMessage("§cUnknown ritual subcommand. Use /ritual for help.");
      }
      return true;
   }

   @Override
   public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
      if (args.length == 1) return partial(List.of("create", "reward", "ingredient", "delete", "list"), args[0]);
      if (args.length == 2) {
         ConfigurationSection altars = SMPCore.getPlugin().getConfig().getConfigurationSection("altars");
         return altars == null ? List.of() : partial(new ArrayList<>(altars.getKeys(false)), args[1]);
      }
      if (args.length == 3 && args[0].equalsIgnoreCase("ingredient")) {
         return partial(java.util.Arrays.stream(Material.values()).filter(Material::isItem).map(Material::name).toList(), args[2]);
      }
      return List.of();
   }

   private static List<String> partial(List<String> options, String start) {
      return options.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(start.toLowerCase(Locale.ROOT))).toList();
   }

   private static boolean playerOnly(CommandSender sender) {
      sender.sendMessage("§cThis command can only be used by a player.");
      return true;
   }
}
