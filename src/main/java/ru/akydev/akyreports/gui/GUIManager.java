package ru.akydev.akyreports.gui;

import org.bukkit.entity.Player;
import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.models.Report;

import java.util.List;

public class GUIManager {
    
    private final AkyReports plugin;
    
    public GUIManager(AkyReports plugin) {
        this.plugin = plugin;
    }
    
    public void openReportsGUI(Player player) {
        plugin.getDataManager().getActiveReports().thenAccept(reports -> {
            if (reports.isEmpty()) {
                player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
                    plugin.getConfig().getString("messages.prefix") + "&7Нет активных жалоб."));
                return;
            }
            
            new ReportGUI(plugin, reports).open(player);
        });
    }
    
    public void openReportInfo(Player player, Report report) {
        player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
            "&6=== Информация о жалобе #" + report.getId() + " ==="));
        player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
            "&7Жалобщик: &f" + report.getReporterName()));
        player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
            "&7Нарушитель: &f" + report.getAccusedName()));
        player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
            "&7Причина: &f" + getReasonName(report.getReason())));
        
        if (report.getDetails() != null && !report.getDetails().isEmpty()) {
            player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
                "&7Детали: &f" + report.getDetails()));
        }
        
        String statusColor = getStatusColor(report.getStatus());
        player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
            "&7Статус: " + statusColor + report.getStatus()));
        
        if (report.getModeratorName() != null) {
            player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
                "&7Модератор: &f" + report.getModeratorName()));
        }
        
        if (report.getResolutionComment() != null) {
            player.sendMessage(ru.akydev.akyreports.utils.MessageUtils.color(
                "&7Комментарий: &f" + report.getResolutionComment()));
        }
    }
    
    private String getStatusColor(Report.Status status) {
        switch (status) {
            case NEW: return "&a";
            case IN_PROGRESS: return "&e";
            case RESOLVED: return "&2";
            case REJECTED: return "&c";
            default: return "&7";
        }
    }
    
    private String getReasonName(String reason) {
        return plugin.getConfig().getString("reasons." + reason + ".name", reason);
    }
}
