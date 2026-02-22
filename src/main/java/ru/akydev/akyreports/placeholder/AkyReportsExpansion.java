package ru.akydev.akyreports.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.models.Report;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class AkyReportsExpansion extends PlaceholderExpansion {
    
    private final AkyReports plugin;
    
    public AkyReportsExpansion(AkyReports plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public String getIdentifier() {
        return "akyreports";
    }
    
    @Override
    public String getAuthor() {
        return "AkyDev";
    }
    
    @Override
    public String getVersion() {
        return "1.0.0";
    }
    
    @Override
    public boolean canRegister() {
        return true;
    }
    
    @Override
    public boolean persist() {
        return true;
    }
    
    @Override
    public String onPlaceholderRequest(Player player, String params) {
        if (player == null) {
            return "";
        }
        
        if (params.equals("reported")) {
            return getReportedCount(player.getUniqueId());
        }
        
        if (params.equals("reports_made")) {
            return getReportsMadeCount(player.getUniqueId());
        }
        
        if (params.equals("active_reports")) {
            return getActiveReportsCount(player.getUniqueId());
        }
        
        if (params.equals("mod_queue")) {
            if (player.hasPermission("akyreports.mod")) {
                return getModQueueCount();
            } else {
                return "0";
            }
        }
        
        return null;
    }
    
    private String getReportedCount(UUID playerUuid) {
        try {
            CompletableFuture<Integer> future = plugin.getDataManager().getPlayerReports(playerUuid)
                .thenApply(reports -> (int) reports.stream()
                    .filter(report -> report.getAccusedUuid().equals(playerUuid))
                    .count());
            
            return String.valueOf(future.get());
        } catch (Exception e) {
            plugin.getLogger().warning("Не удалось получить количество жалоб на игрока: " + e.getMessage());
            return "0";
        }
    }
    
    private String getReportsMadeCount(UUID playerUuid) {
        try {
            CompletableFuture<Integer> future = plugin.getDataManager().getPlayerReports(playerUuid)
                .thenApply(List::size);
            
            return String.valueOf(future.get());
        } catch (Exception e) {
            plugin.getLogger().warning("Не удалось получить количество поданных жалоб: " + e.getMessage());
            return "0";
        }
    }
    
    private String getActiveReportsCount(UUID playerUuid) {
        try {
            CompletableFuture<Integer> future = plugin.getDataManager().getActiveReportCount(playerUuid);
            return String.valueOf(future.get());
        } catch (Exception e) {
            plugin.getLogger().warning("Не удалось получить количество активных жалоб: " + e.getMessage());
            return "0";
        }
    }
    
    private String getModQueueCount() {
        try {
            CompletableFuture<Integer> future = plugin.getDataManager().getActiveReports()
                .thenApply(List::size);
            
            return String.valueOf(future.get());
        } catch (Exception e) {
            plugin.getLogger().warning("Не удалось получить размер очереди модерации: " + e.getMessage());
            return "0";
        }
    }
}
