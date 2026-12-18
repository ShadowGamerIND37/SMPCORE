package ametiszt.smpCore.Utils;

import ametiszt.smpCore.SMPCore;
import java.io.File;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class Messages {
   private static FileConfiguration messages;
   private static String prefix;

   public static void loadMessages() {
      File messagesFile = new File(SMPCore.getPlugin().getDataFolder(), "messages.yml");
      if (!messagesFile.exists()) {
         SMPCore.getPlugin().saveResource("messages.yml", false);
      }

      messages = YamlConfiguration.loadConfiguration(messagesFile);
      prefix = messages.getString("prefix");
   }

   public static String getString(String path, String def) {
      return messages.getString(path, def).replace("%prefix%", prefix);
   }
}
