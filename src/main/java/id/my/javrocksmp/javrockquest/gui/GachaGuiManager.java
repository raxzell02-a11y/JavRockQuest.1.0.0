package id.my.javrocksmp.javrockquest.gui;

import id.my.javrocksmp.javrockquest.JavrockQuestPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class GachaGuiManager implements Listener {

    private record RewardOption(String id, String name, Material material, int weight, List<String> commands) {}

    private static final class GachaHolder implements InventoryHolder {
        private final UUID ownerId;

        private GachaHolder(UUID ownerId) {
            this.ownerId = ownerId;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private final JavrockQuestPlugin plugin;
    private final Map<UUID, BukkitTask> activeSpins = new HashMap<>();

    public GachaGuiManager(JavrockQuestPlugin plugin) {
        this.plugin = plugin;
    }

    public void openAndSpin(Player player) {
        List<RewardOption> options = loadRewards();
        if (options.isEmpty()) return;

        cancelSpin(player.getUniqueId());

        String title = plugin.color(plugin.getConfig().getString("gui.title", "&8&lGacha Reward..."));
        Inventory inv = Bukkit.createInventory(new GachaHolder(player.getUniqueId()), 27, title);

        ItemStack glass = createPane(Material.GRAY_STAINED_GLASS_PANE, " ");
        ItemStack pointer = createPane(Material.LIME_STAINED_GLASS_PANE, plugin.color("&a&l▼ HADIAH TERPILIH ▼"));

        for (int i = 0; i < 27; i++) {
            inv.setItem(i, glass);
        }
        inv.setItem(4, pointer);
        inv.setItem(22, pointer);

        player.openInventory(inv);

        int maxTicks = Math.max(6, plugin.getConfig().getInt("gui.spin-ticks", 28));
        int period = Math.max(1, plugin.getConfig().getInt("gui.spin-period-ticks", 3));
        int closeDelay = Math.max(10, plugin.getConfig().getInt("gui.close-delay-ticks", 30));

        final int[] step = {0};
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline()) {
                cancelSpin(player.getUniqueId());
                return;
            }

            for (int i = 0; i < 9; i++) {
                RewardOption opt = options.get((step[0] + i) % options.size());
                inv.setItem(9 + i, toDisplayItem(opt));
            }

            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.2f + (step[0] * 0.03f));
            step[0]++;

            if (step[0] >= maxTicks) {
                cancelSpin(player.getUniqueId());
                RewardOption winner = pickWeighted(options);
                inv.setItem(13, toDisplayItem(winner));
                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

                executeReward(player, winner);

                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() instanceof GachaHolder) {
                        player.closeInventory();
                    }
                }, closeDelay);
            }
        }, 1L, period);

        activeSpins.put(player.getUniqueId(), task);
    }

    private void executeReward(Player player, RewardOption reward) {
        for (String rawCmd : reward.commands()) {
            String cmd = rawCmd.replace("{player}", player.getName()).trim();
            if (!cmd.isEmpty()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            }
        }

        String wonMsg = plugin.getConfig().getString(
                "messages.gacha-won",
                "&aKamu mendapatkan {reward_name}&a!"
        ).replace("{reward_name}", reward.name());
        player.sendMessage(plugin.prefix() + plugin.color(wonMsg));
    }

    private RewardOption pickWeighted(List<RewardOption> options) {
        int total = 0;
        for (RewardOption opt : options) {
            total += Math.max(1, opt.weight());
        }
        int roll = ThreadLocalRandom.current().nextInt(total);
        int acc = 0;
        for (RewardOption opt : options) {
            acc += Math.max(1, opt.weight());
            if (roll < acc) return opt;
        }
        return options.get(0);
    }

    private List<RewardOption> loadRewards() {
        List<RewardOption> list = new ArrayList<>();
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("rewards");
        if (sec == null) return list;

        for (String key : sec.getKeys(false)) {
            ConfigurationSection entry = sec.getConfigurationSection(key);
            if (entry == null) continue;

            String name = entry.getString("name", key);
            String matName = entry.getString("material", "CHEST");
            Material mat = Material.matchMaterial(matName);
            if (mat == null) mat = Material.CHEST;

            int weight = Math.max(1, entry.getInt("weight", 10));
            List<String> cmds = entry.getStringList("commands");
            list.add(new RewardOption(key, name, mat, weight, cmds));
        }
        return list;
    }

    private ItemStack toDisplayItem(RewardOption opt) {
        ItemStack stack = new ItemStack(opt.material());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.color(opt.name()));
            meta.setLore(List.of(plugin.color("&7Chance bobot: &e" + opt.weight())));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private ItemStack createPane(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof GachaHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof GachaHolder) {
            event.setCancelled(true);
        }
    }

    public void cancelSpin(UUID uuid) {
        BukkitTask task = activeSpins.remove(uuid);
        if (task != null) task.cancel();
    }

    public void cancelAll() {
        for (BukkitTask task : activeSpins.values()) {
            task.cancel();
        }
        activeSpins.clear();
    }
}
