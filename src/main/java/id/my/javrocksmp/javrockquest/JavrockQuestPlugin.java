package id.my.javrocksmp.javrockquest;

import id.my.javrocksmp.javrockquest.command.QuestCommand;
import id.my.javrocksmp.javrockquest.gui.GachaGuiManager;
import id.my.javrocksmp.javrockquest.listener.ChatQuestListener;
import id.my.javrocksmp.javrockquest.quest.QuestManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class JavrockQuestPlugin extends JavaPlugin {

    private QuestManager questManager;
    private GachaGuiManager gachaGuiManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.gachaGuiManager = new GachaGuiManager(this);
        this.questManager = new QuestManager(this, gachaGuiManager);

        Bukkit.getPluginManager().registerEvents(new ChatQuestListener(this, questManager), this);
        Bukkit.getPluginManager().registerEvents(gachaGuiManager, this);

        PluginCommand cmd = getCommand("jquest");
        if (cmd != null) {
            QuestCommand executor = new QuestCommand(this, questManager);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        if (getConfig().getBoolean("settings.auto-start", true)) {
            questManager.startScheduler();
        }
    }

    @Override
    public void onDisable() {
        if (questManager != null) {
            questManager.stopAll();
        }
        if (gachaGuiManager != null) {
            gachaGuiManager.cancelAll();
        }
    }

    public String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    public String prefix() {
        return color(getConfig().getString("messages.prefix", "&b&lQuest &8» &f"));
    }
}
