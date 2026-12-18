package ametiszt.smpCore.Utils;

import ametiszt.smpCore.SMPCore;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

public class Config {
   public static boolean getBoolean(String path, boolean def) {
      return SMPCore.getPlugin().getConfig().getBoolean(path, def);
   }

   public static ConfigurationSection getConfigurationSection(String path) {
      return SMPCore.getPlugin().getConfig().getConfigurationSection(path);
   }

   public static List<String> getStringList(String path) {
      return SMPCore.getPlugin().getConfig().getStringList(path);
   }

   public static String getString(String path, String def) {
      return SMPCore.getPlugin().getConfig().getString(path, def);
   }
}
