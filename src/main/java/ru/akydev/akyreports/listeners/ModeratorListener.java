package ru.akydev.akyreports.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.utils.MessageUtils;

public class ModeratorListener implements Listener {
    
    private final AkyReports plugin;
    
    public ModeratorListener(AkyReports plugin) {
        this.plugin = plugin;
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        if (!player.hasPermission("akyreports.mod")) {
            return;
        }
        
        plugin.getDataManager().getActiveReports()
            .thenAccept(reports -> {
                if (reports.isEmpty()) {
                    return;
                }
                
                String prefix = plugin.getConfig().getString("messages.prefix");
                String message = MessageUtils.color(prefix + "&eЕсть &f" + reports.size() + " &eактивных жалоб, ожидающих модерации.");
                
                player.sendMessage(message);
            });
    }
}
