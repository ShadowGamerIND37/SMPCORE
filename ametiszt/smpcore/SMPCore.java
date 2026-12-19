package ametiszt.smpCore;

import ametiszt.smpCore.Commands.SMPCoreCommand;
import ametiszt.smpCore.Commands.ArchiveCommands;
import ametiszt.smpCore.Commands.RitualCommand;
import ametiszt.smpCore.Listeners.CraftItemListener;
import ametiszt.smpCore.Listeners.ArchiveGameplayListener;
import ametiszt.smpCore.Listeners.ArchiveRuleListener;
import ametiszt.smpCore.Listeners.AltarListener;
import ametiszt.smpCore.Listeners.AfkProtectionListener;
import ametiszt.smpCore.Listeners.EnchantItemListener;
import ametiszt.smpCore.Listeners.EntityPickupListener;
import ametiszt.smpCore.Listeners.EntityResurrectListener;
import ametiszt.smpCore.Listeners.ExplosionListener;
import ametiszt.smpCore.Listeners.InventoryClickListener;
import ametiszt.smpCore.Listeners.PlayerChangedWorldListener;
import ametiszt.smpCore.Listeners.PlayerInteractListener;
import ametiszt.smpCore.Listeners.PrepareAnvilListener;
import ametiszt.smpCore.Utils.Messages;
import ametiszt.smpCore.Utils.Utils;
import ametiszt.smpCore.Utils.SettingsMenu;
import ametiszt.smpcore.libs.bstats.bukkit.Metrics;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public final class SMPCore extends JavaPlugin {
   private static JavaPlugin plugin;

   public void onEnable() {
      int pluginId = 29582;
      new Metrics(this, pluginId);
      plugin = this;

      for(Listener listener : Set.of(new EnchantItemListener(), new ExplosionListener(), new InventoryClickListener(), new PrepareAnvilListener(), new EntityPickupListener(), new PlayerInteractListener(), new EntityResurrectListener(), new PlayerChangedWorldListener(), new CraftItemListener(), new ArchiveGameplayListener(), new ArchiveRuleListener(), new AltarListener(), new AfkProtectionListener(), new SettingsMenu())) {
         Bukkit.getServer().getPluginManager().registerEvents(listener, this);
      }

      this.saveDefaultConfig();
      Messages.loadMessages();
      Utils.loadEnchantLimits();
      Utils.loadDisabledEnchants();
      Utils.loadItemLimits();
      Utils.loadDisabledItems();
      Utils.loadCraftingRecipes();
      Utils.loadDisabledPotions();
      Utils.loadPotionLimits();
      if (getConfig().getBoolean("heavy.item_limit_enabled", true)
         && getConfig().getBoolean("heavy.continuous_item_limit", true)) {
         long interval = Math.max(1L, getConfig().getLong("heavy.item_limit_check_interval", 20L));
         Bukkit.getScheduler().runTaskTimer(this, () -> Bukkit.getOnlinePlayers()
            .forEach(Utils::enforceInventoryItemLimits), interval, interval);
      }
      PluginCommand pvpControl = this.getCommand("smpcore");
      if (pvpControl != null) {
         SMPCoreCommand command = new SMPCoreCommand();
         pvpControl.setExecutor(command);
         pvpControl.setTabCompleter(command);
      }

      PluginCommand ritualCommand = this.getCommand("ritual");
      if (ritualCommand != null) {
         RitualCommand executor = new RitualCommand();
         ritualCommand.setExecutor(executor);
         ritualCommand.setTabCompleter(executor);
      }

      ArchiveCommands archiveCommands = new ArchiveCommands();
      Bukkit.getPluginManager().registerEvents(archiveCommands, this);
      for (String name : Set.of("msg", "reply", "sbroadcast", "worldtp", "vanish", "invsee", "endersee", "setcustomspawn", "setrespawnspawn", "whitelistplus", "start", "stopgrace", "itemlimit", "banitem", "enchant", "sckit", "settings")) {
         PluginCommand importedCommand = this.getCommand(name);
         if (importedCommand != null) {
            importedCommand.setExecutor(archiveCommands);
            importedCommand.setTabCompleter(archiveCommands);
         }
      }

      Bukkit.getConsoleSender().sendMessage(Component.text("[SMPCore] Plugin has been enabled!").color(NamedTextColor.GREEN));
   }

   @Override
   public void onDisable() {
      ArchiveGameplayListener.resetState();
      plugin = null;
   }

   public static JavaPlugin getPlugin() {
      return plugin;
   }
}
