package id.my.javrocksmp.javrockquest.quest;

import id.my.javrocksmp.javrockquest.JavrockQuestPlugin;
import id.my.javrocksmp.javrockquest.gui.GachaGuiManager;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class QuestManager {

    private final JavrockQuestPlugin plugin;
    private final GachaGuiManager gachaGuiManager;

    private final List<QuestEntry> quests = new ArrayList<>();
    private BukkitTask schedulerTask;
    private BukkitTask timeoutTask;

    private QuestEntry activeQuest;
    private boolean claimed = false;
    private boolean running = false;

    public QuestManager(JavrockQuestPlugin plugin, GachaGuiManager gachaGuiManager) {
        this.plugin = plugin;
        this.gachaGuiManager = gachaGuiManager;
        reloadQuests();
    }

    public void reloadQuests() {
        quests.clear();
        List<Map<?, ?>> rawList = plugin.getConfig().getMapList("quests");
        for (Map<?, ?> map : rawList) {
            Object qObj = map.get("question");
            Object aObj = map.get("answers");
            if (qObj == null || !(aObj instanceof List<?> ansList)) continue;

            List<String> answers = new ArrayList<>();
            for (Object item : ansList) {
                if (item != null) answers.add(String.valueOf(item));
            }
            if (!answers.isEmpty()) {
                quests.add(new QuestEntry(String.valueOf(qObj), answers));
            }
        }
    }

    public void startScheduler() {
        stopScheduler();
        running = true;

        int intervalSec = Math.max(10, plugin.getConfig().getInt("settings.interval-seconds", 300));
        long periodTicks = intervalSec * 20L;

        schedulerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::triggerQuest, 100L, periodTicks);
    }

    public void stopScheduler() {
        running = false;
        if (schedulerTask != null) {
            schedulerTask.cancel();
            schedulerTask = null;
        }
    }

    public void stopAll() {
        stopScheduler();
        cancelTimeout();
        activeQuest = null;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean hasActiveQuest() {
        return activeQuest != null && !claimed;
    }

    public void triggerQuest() {
        if (quests.isEmpty()) {
            reloadQuests();
            if (quests.isEmpty()) return;
        }

        int minPlayers = Math.max(0, plugin.getConfig().getInt("settings.min-players", 1));
        if (Bukkit.getOnlinePlayers().size() < minPlayers) return;

        cancelTimeout();
        QuestEntry picked = quests.get(ThreadLocalRandom.current().nextInt(quests.size()));
        this.activeQuest = picked;
        this.claimed = false;

        String msg = plugin.getConfig().getString(
                "messages.quest-start",
                "&aQuest baru! Jawab di chat: &e{question}"
        ).replace("{question}", picked.question());

        Bukkit.broadcastMessage(plugin.prefix() + plugin.color(msg));

        int timeoutSec = plugin.getConfig().getInt("settings.timeout-seconds", 120);
        if (timeoutSec > 0) {
            timeoutTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (activeQuest == picked && !claimed) {
                    String tMsg = plugin.getConfig().getString(
                            "messages.quest-timeout",
                            "&cWaktu habis! Jawaban: &e{answer}"
                    ).replace("{answer}", picked.primaryAnswer());
                    Bukkit.broadcastMessage(plugin.prefix() + plugin.color(tMsg));
                    activeQuest = null;
                }
            }, timeoutSec * 20L);
        }
    }

    public synchronized boolean tryClaim(Player player, String message) {
        if (activeQuest == null || claimed) return false;
        if (!activeQuest.matches(message)) return false;

        claimed = true;
        QuestEntry solved = activeQuest;
        activeQuest = null;
        cancelTimeout();

        Bukkit.getScheduler().runTask(plugin, () -> {
            String broadcast = plugin.getConfig().getString(
                    "messages.winner-broadcast",
                    "&a{player} &ftelah berhasil menebak &e{answer}&f!"
            )
                    .replace("{player}", player.getName())
                    .replace("{answer}", solved.primaryAnswer());

            Bukkit.broadcastMessage(plugin.prefix() + plugin.color(broadcast));
            gachaGuiManager.openAndSpin(player);
        });
        return true;
    }

    public ConfigurationSection getRewardsSection() {
        return plugin.getConfig().getConfigurationSection("rewards");
    }

    public List<String> getRewardKeys() {
        ConfigurationSection sec = getRewardsSection();
        if (sec == null) return Collections.emptyList();
        return new ArrayList<>(sec.getKeys(false));
    }

    private void cancelTimeout() {
        if (timeoutTask != null) {
            timeoutTask.cancel();
            timeoutTask = null;
        }
    }
}
