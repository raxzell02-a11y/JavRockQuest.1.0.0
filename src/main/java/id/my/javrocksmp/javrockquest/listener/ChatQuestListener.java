package id.my.javrocksmp.javrockquest.listener;

import id.my.javrocksmp.javrockquest.JavrockQuestPlugin;
import id.my.javrocksmp.javrockquest.quest.QuestManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public final class ChatQuestListener implements Listener {

    private final JavrockQuestPlugin plugin;
    private final QuestManager questManager;

    public ChatQuestListener(JavrockQuestPlugin plugin, QuestManager questManager) {
        this.plugin = plugin;
        this.questManager = questManager;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (!questManager.hasActiveQuest()) return;

        boolean claimed = questManager.tryClaim(event.getPlayer(), event.getMessage());
        if (claimed && plugin.getConfig().getBoolean("settings.cancel-winning-chat", false)) {
            event.setCancelled(true);
        }
    }
}
