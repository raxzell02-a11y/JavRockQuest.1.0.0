package id.my.javrocksmp.javrockquest.command;

import id.my.javrocksmp.javrockquest.JavrockQuestPlugin;
import id.my.javrocksmp.javrockquest.quest.QuestManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

public final class QuestCommand implements CommandExecutor, TabCompleter {

    private final JavrockQuestPlugin plugin;
    private final QuestManager questManager;

    public QuestCommand(JavrockQuestPlugin plugin, QuestManager questManager) {
        this.plugin = plugin;
        this.questManager = questManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("javrockquest.admin")) {
            sender.sendMessage(plugin.prefix() + plugin.color(plugin.getConfig().getString("messages.no-permission", "&cNo permission.")));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(plugin.prefix() + plugin.color("&e/jquest <reload|start|stop|status>"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadConfig();
                questManager.reloadQuests();
                questManager.startScheduler();
                sender.sendMessage(plugin.prefix() + plugin.color("&aConfig & quest berhasil di-reload."));
            }
            case "start" -> {
                questManager.startScheduler();
                questManager.triggerQuest();
                sender.sendMessage(plugin.prefix() + plugin.color("&aScheduler quest dimulai."));
            }
            case "stop" -> {
                questManager.stopAll();
                sender.sendMessage(plugin.prefix() + plugin.color("&cScheduler quest dihentikan."));
            }
            case "status" -> {
                sender.sendMessage(plugin.prefix() + plugin.color("&7Running: &e" + questManager.isRunning()
                        + " &7| ActiveQuest: &e" + questManager.hasActiveQuest()
                        + " &7| Rewards: &e" + questManager.getRewardKeys().size()));
            }
            default -> sender.sendMessage(plugin.prefix() + plugin.color("&e/jquest <reload|start|stop|status>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return List.of("reload", "start", "stop", "status");
        }
        return List.of();
    }
}
