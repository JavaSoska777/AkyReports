package ru.akydev.akyreports.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.utils.MessageUtils;

public class ReportListener implements Listener {
    
    private final AkyReports plugin;
    
    public ReportListener(AkyReports plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        if (player.hasPermission("akyreports.staff")) {
            plugin.getDataManager().getActiveReports().thenAccept(reports -> {
                if (!reports.isEmpty()) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        "&eЕсть &f" + reports.size() + " &eактивных жалоб! Используйте &f/reports&e для просмотра."));
                }
            });
        }
    }
    
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        
        if (player.hasPermission("akyreports.staff")) {
            plugin.getDataManager().getActiveReports().thenAccept(reports -> {
                reports.stream()
                    .filter(report -> player.getUniqueId().equals(report.getModeratorUuid()))
                    .filter(report -> report.isInProgress())
                    .forEach(report -> {
                        plugin.getDataManager().updateReportStatus(
                            report.getId(),
                            "NEW",
                            null,
                            null,
                            "Модератор вышел с сервера"
                        );
                    });
            });
        }
    }
    
    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage().toLowerCase();
        
        if (!player.hasPermission("akyreports.bypass.chat")) {
            java.util.List<String> bannedWords = plugin.getConfig().getStringList("settings.banned-words");
            
            for (String word : bannedWords) {
                if (message.contains(word.toLowerCase())) {
                    event.setCancelled(true);
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        "&cСообщение содержит запрещенные слова."));
                    return;
                }
            }
        }
    }
}
