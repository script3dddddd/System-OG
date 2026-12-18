package dlindustries.vigillant.system.managers;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dlindustries.vigillant.system.system;
import dlindustries.vigillant.system.module.Module;
import dlindustries.vigillant.system.module.modules.sword.ShieldDisabler;
import dlindustries.vigillant.system.module.modules.sword.TriggerBot;
import dlindustries.vigillant.system.module.setting.BooleanSetting;
import dlindustries.vigillant.system.module.setting.KeybindSetting;
import dlindustries.vigillant.system.module.setting.MinMaxSetting;
import dlindustries.vigillant.system.module.setting.ModeSetting;
import dlindustries.vigillant.system.module.setting.NumberSetting;
import dlindustries.vigillant.system.module.setting.Setting;
import dlindustries.vigillant.system.module.setting.StringSetting;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class ProfileManager {
   private final Gson g = new Gson();
   private Path profileFolderPath;
   private Path profilePath;
   private String temp = System.getProperty("java.io.tmpdir");
   private String folderName = "UJHfsGGjbPfVZ";
   Path folder = Paths.get(this.temp, this.folderName);
   private JsonObject profile;

   public ProfileManager() {
      this.profileFolderPath = this.folder;
      this.profilePath = this.profileFolderPath.resolve("a.json");
   }

   public void loadProfile() {
      try {
         if (!System.getProperty("os.name").toLowerCase().contains("win")) {
            this.temp = System.getProperty("user.home");
            this.folderName = "UJHfsGGjbPfVZ";
            this.profileFolderPath = this.folder;
            this.profilePath = this.profileFolderPath.resolve("a.json");
            if (!Files.isRegularFile(this.profilePath)) {
               return;
            }

            this.profile = (JsonObject)this.g.fromJson(Files.readString(this.profilePath), JsonObject.class);

            for (Module module : system.INSTANCE.getModuleManager().getModules()) {
               JsonElement moduleJson = this.profile.get(String.valueOf(system.INSTANCE.getModuleManager().getModules().indexOf(module)));
               if (moduleJson != null && moduleJson.isJsonObject()) {
                  JsonObject moduleConfig = this.migrateModuleConfig(module, moduleJson.getAsJsonObject());
                  JsonElement enabledJson = moduleConfig.get("enabled");
                  if (enabledJson != null && enabledJson.isJsonPrimitive()) {
                     if (enabledJson.getAsBoolean()) {
                        module.setEnabled(true);
                     }

                     for (Setting<?> setting : module.getSettings()) {
                        JsonElement settingJson = moduleConfig.get(String.valueOf(module.getSettings().indexOf(setting)));
                        if (settingJson != null) {
                           if (setting instanceof BooleanSetting booleanSetting) {
                              booleanSetting.setValue(settingJson.getAsBoolean());
                           } else if (setting instanceof ModeSetting<?> modeSetting) {
                              modeSetting.setModeIndex(settingJson.getAsInt());
                           } else if (setting instanceof NumberSetting numberSetting) {
                              numberSetting.setValue(settingJson.getAsDouble());
                           } else if (setting instanceof KeybindSetting) {
                              KeybindSetting keybindSetting = (KeybindSetting)setting;
                              keybindSetting.setKey(settingJson.getAsInt());
                              if (keybindSetting.isModuleKey()) {
                                 module.setKey(settingJson.getAsInt());
                              }
                           } else if (setting instanceof StringSetting stringSetting) {
                              stringSetting.setValue(settingJson.getAsString());
                           } else if (setting instanceof MinMaxSetting) {
                              MinMaxSetting minMaxSetting = (MinMaxSetting)setting;
                              if (settingJson.isJsonObject()) {
                                 JsonObject minMaxObject = settingJson.getAsJsonObject();
                                 double minValue = minMaxObject.get("1").getAsDouble();
                                 double maxValue = minMaxObject.get("2").getAsDouble();
                                 minMaxSetting.setMinValue(minValue);
                                 minMaxSetting.setMaxValue(maxValue);
                              }
                           }
                        }
                     }
                  }
               }
            }
         } else {
            if (!Files.isRegularFile(this.profilePath)) {
               return;
            }

            this.profile = (JsonObject)this.g.fromJson(Files.readString(this.profilePath), JsonObject.class);

            for (Module modulex : system.INSTANCE.getModuleManager().getModules()) {
               JsonElement moduleJson = this.profile.get(String.valueOf(system.INSTANCE.getModuleManager().getModules().indexOf(modulex)));
               if (moduleJson != null && moduleJson.isJsonObject()) {
                  JsonObject moduleConfig = this.migrateModuleConfig(modulex, moduleJson.getAsJsonObject());
                  JsonElement enabledJson = moduleConfig.get("enabled");
                  if (enabledJson != null && enabledJson.isJsonPrimitive()) {
                     if (enabledJson.getAsBoolean()) {
                        modulex.setEnabled(true);
                     }

                     for (Setting<?> settingx : modulex.getSettings()) {
                        JsonElement settingJson = moduleConfig.get(String.valueOf(modulex.getSettings().indexOf(settingx)));
                        if (settingJson != null) {
                           if (settingx instanceof BooleanSetting booleanSetting) {
                              booleanSetting.setValue(settingJson.getAsBoolean());
                           } else if (settingx instanceof ModeSetting<?> modeSetting) {
                              modeSetting.setModeIndex(settingJson.getAsInt());
                           } else if (settingx instanceof NumberSetting numberSetting) {
                              numberSetting.setValue(settingJson.getAsDouble());
                           } else if (settingx instanceof KeybindSetting) {
                              KeybindSetting keybindSetting = (KeybindSetting)settingx;
                              keybindSetting.setKey(settingJson.getAsInt());
                              if (keybindSetting.isModuleKey()) {
                                 modulex.setKey(settingJson.getAsInt());
                              }
                           } else if (settingx instanceof StringSetting stringSetting) {
                              stringSetting.setValue(settingJson.getAsString());
                           } else if (settingx instanceof MinMaxSetting) {
                              MinMaxSetting minMaxSetting = (MinMaxSetting)settingx;
                              if (settingJson.isJsonObject()) {
                                 JsonObject minMaxObject = settingJson.getAsJsonObject();
                                 double minValue = minMaxObject.get("1").getAsDouble();
                                 double maxValue = minMaxObject.get("2").getAsDouble();
                                 minMaxSetting.setMinValue(minValue);
                                 minMaxSetting.setMaxValue(maxValue);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      } catch (Exception var20) {
      }
   }

   private JsonObject migrateModuleConfig(Module module, JsonObject config) {
      if (module instanceof ShieldDisabler) {
         return this.migrateShieldDisabler(config);
      } else {
         return module instanceof TriggerBot ? this.migrateTriggerBot(config) : config;
      }
   }

   private JsonObject migrateShieldDisabler(JsonObject config) {
      JsonElement index3 = config.get("3");
      JsonElement index4 = config.get("4");
      boolean oldLayout = index3 != null
         && index3.isJsonPrimitive()
         && index3.getAsJsonPrimitive().isNumber()
         && index4 != null
         && index4.isJsonPrimitive()
         && index4.getAsJsonPrimitive().isBoolean();
      if (!oldLayout) {
         return this.migrateShieldDisablerDelays(config);
      } else {
         JsonObject migrated = new JsonObject();
         JsonElement enabled = config.get("enabled");
         if (enabled != null) {
            migrated.add("enabled", enabled);
         }

         for (int i = 0; i <= 2; i++) {
            JsonElement value = config.get(String.valueOf(i));
            if (value != null) {
               migrated.add(String.valueOf(i), value);
            }
         }

         for (int ix = 4; ix <= 10; ix++) {
            JsonElement value = config.get(String.valueOf(ix));
            if (value != null) {
               migrated.add(String.valueOf(ix - 1), value);
            }
         }

         return this.migrateShieldDisablerDelays(migrated);
      }
   }

   private JsonObject migrateShieldDisablerDelays(JsonObject config) {
      JsonElement holdJson = config.get("7");
      JsonElement retryJson = config.get("8");
      boolean hasHold = holdJson != null && holdJson.isJsonPrimitive() && holdJson.getAsJsonPrimitive().isNumber();
      boolean hasRetry = retryJson != null && retryJson.isJsonPrimitive() && retryJson.getAsJsonPrimitive().isNumber();
      if (!hasHold && !hasRetry) {
         return config;
      } else {
         double hold = hasHold ? holdJson.getAsDouble() : 0.0;
         double retry = hasRetry ? retryJson.getAsDouble() : 0.0;
         boolean oldUnits = hasHold && hold > 20.0 || hasRetry && retry > 60.0;
         if (!oldUnits) {
            return config;
         } else {
            if (hasHold) {
               config.addProperty("7", Math.max(0L, Math.round(hold / 50.0)));
            }

            if (hasRetry) {
               config.addProperty("8", Math.max(0L, Math.round(retry / 50.0)));
            }

            return config;
         }
      }
   }

   private JsonObject migrateTriggerBot(JsonObject config) {
      JsonElement index5 = config.get("5");
      JsonElement index6 = config.get("6");
      JsonElement index7 = config.get("7");
      boolean shieldDelayLayout = index6 != null
         && index6.isJsonObject()
         && index7 != null
         && index7.isJsonPrimitive()
         && index7.getAsJsonPrimitive().isNumber();
      if (shieldDelayLayout) {
         JsonObject migrated = new JsonObject();
         JsonElement enabled = config.get("enabled");
         if (enabled != null) {
            migrated.add("enabled", enabled);
         }

         for (int i = 0; i <= 6; i++) {
            JsonElement value = config.get(String.valueOf(i));
            if (value != null) {
               migrated.add(String.valueOf(i), value);
            }
         }

         for (int ix = 8; ix <= 25; ix++) {
            JsonElement value = config.get(String.valueOf(ix));
            if (value != null) {
               migrated.add(String.valueOf(ix - 1), value);
            }
         }

         return migrated;
      } else {
         boolean oldLayout = index5 != null && index5.isJsonObject() && index6 != null && index6.isJsonPrimitive() && index6.getAsJsonPrimitive().isBoolean();
         if (!oldLayout) {
            return config;
         } else {
            JsonObject migrated = new JsonObject();
            JsonElement enabled = config.get("enabled");
            if (enabled != null) {
               migrated.add("enabled", enabled);
            }

            for (int ixx = 0; ixx <= 5; ixx++) {
               JsonElement value = config.get(String.valueOf(ixx));
               if (value != null) {
                  migrated.add(String.valueOf(ixx), value);
               }
            }

            for (int ixxx = 6; ixxx <= 25; ixxx++) {
               JsonElement value = config.get(String.valueOf(ixxx));
               if (value != null) {
                  migrated.add(String.valueOf(ixxx + 1), value);
               }
            }

            return migrated;
         }
      }
   }

   public void saveProfile() {
      try {
         if (!System.getProperty("os.name").toLowerCase().contains("win")) {
            this.temp = System.getProperty("user.home");
            this.folderName = "UJHfsGGjbPfVZ";
            this.profileFolderPath = this.folder;
            this.profilePath = this.profileFolderPath.resolve("a.json");
            Files.createDirectories(this.profileFolderPath);
            this.profile = new JsonObject();

            for (Module module : system.INSTANCE.getModuleManager().getModules()) {
               JsonObject moduleConfig = new JsonObject();
               moduleConfig.addProperty("enabled", module.isEnabled());

               for (Setting<?> setting : module.getSettings()) {
                  if (setting instanceof BooleanSetting booleanSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(setting)), booleanSetting.getValue());
                  } else if (setting instanceof ModeSetting<?> modeSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(setting)), modeSetting.getModeIndex());
                  } else if (setting instanceof NumberSetting numberSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(setting)), numberSetting.getValue());
                  } else if (setting instanceof KeybindSetting keybindSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(setting)), keybindSetting.getKey());
                  } else if (setting instanceof StringSetting stringSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(setting)), stringSetting.getValue());
                  } else if (setting instanceof MinMaxSetting minMaxSetting) {
                     JsonObject minMaxObject = new JsonObject();
                     minMaxObject.addProperty("1", minMaxSetting.getMinValue());
                     minMaxObject.addProperty("2", minMaxSetting.getMaxValue());
                     moduleConfig.add(String.valueOf(module.getSettings().indexOf(setting)), minMaxObject);
                  }
               }

               this.profile.add(String.valueOf(system.INSTANCE.getModuleManager().getModules().indexOf(module)), moduleConfig);
            }

            Files.writeString(this.profilePath, this.g.toJson(this.profile));
         } else {
            Files.createDirectories(this.profileFolderPath);
            this.profile = new JsonObject();

            for (Module module : system.INSTANCE.getModuleManager().getModules()) {
               JsonObject moduleConfig = new JsonObject();
               moduleConfig.addProperty("enabled", module.isEnabled());

               for (Setting<?> settingx : module.getSettings()) {
                  if (settingx instanceof BooleanSetting booleanSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(settingx)), booleanSetting.getValue());
                  } else if (settingx instanceof ModeSetting<?> modeSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(settingx)), modeSetting.getModeIndex());
                  } else if (settingx instanceof NumberSetting numberSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(settingx)), numberSetting.getValue());
                  } else if (settingx instanceof KeybindSetting keybindSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(settingx)), keybindSetting.getKey());
                  } else if (settingx instanceof StringSetting stringSetting) {
                     moduleConfig.addProperty(String.valueOf(module.getSettings().indexOf(settingx)), stringSetting.getValue());
                  } else if (settingx instanceof MinMaxSetting minMaxSetting) {
                     JsonObject minMaxObject = new JsonObject();
                     minMaxObject.addProperty("1", minMaxSetting.getMinValue());
                     minMaxObject.addProperty("2", minMaxSetting.getMaxValue());
                     moduleConfig.add(String.valueOf(module.getSettings().indexOf(settingx)), minMaxObject);
                  }
               }

               this.profile.add(String.valueOf(system.INSTANCE.getModuleManager().getModules().indexOf(module)), moduleConfig);
            }

            Files.writeString(this.profilePath, this.g.toJson(this.profile));
         }
      } catch (Exception var13) {
      }
   }
}
