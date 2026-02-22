package ru.akydev.akyreports.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.gui.ReportGUI;
import ru.akydev.akyreports.models.Report;
import ru.akydev.akyreports.utils.MessageUtils;

import java.util.UUID;

public class ReportsCommand implements CommandExecutor {
    
    private final AkyReports plugin;
    
    public ReportsCommand(AkyReports plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (!player.hasPermission("akyreports.staff")) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.no-permission")));
            return true;
        }
        
        if (args.length == 0) {
            openReportsGUI(player);
            return true;
        }
        
        if (args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("akyreports.admin")) {
                player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.no-permission")));
                return true;
            }
            
            plugin.reloadConfig();
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&aКонфигурация перезагружена!"));
            return true;
        }
        
        if (args[0].equalsIgnoreCase("list")) {
            handleList(player);
            return true;
        }
        
        if (args[0].equalsIgnoreCase("info") && args.length > 1) {
            handleInfo(player, args[1]);
            return true;
        }
        
        if (args[0].equalsIgnoreCase("take") && args.length > 1) {
            handleTake(player, args[1]);
            return true;
        }
        
        if (args[0].equalsIgnoreCase("resolve") && args.length > 1) {
            String comment = args.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)) : "";
            handleResolve(player, args[1], comment);
            return true;
        }
        
        if (args[0].equalsIgnoreCase("reject") && args.length > 1) {
            String comment = args.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)) : "";
            handleReject(player, args[1], comment);
            return true;
        }
        
        showHelp(player);
        return false;
    }
    
    private void openReportsGUI(Player player) {
        plugin.getDataManager().getActiveReports().thenAccept(reports -> {
            if (reports.isEmpty()) {
                player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&7Нет активных жалоб."));
                return;
            }
            
            new ReportGUI(plugin, reports).open(player);
        });
    }
    
    private void handleList(Player player) {
        plugin.getDataManager().getActiveReports().thenAccept(reports -> {
            if (reports.isEmpty()) {
                player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&7Нет активных жалоб."));
                return;
            }
            
            player.sendMessage(MessageUtils.color("&6=== Активные жалобы ==="));
            for (Report report : reports) {
                String statusColor = getStatusColor(report.getStatus());
                player.sendMessage(MessageUtils.color(String.format("&e#%d &7- &f%s &7против &f%s &7- %s%s", 
                    report.getId(), 
                    report.getReporterName(), 
                    report.getAccusedName(), 
                    statusColor + report.getStatus(),
                    report.getModeratorName() != null ? " &7(" + report.getModeratorName() + ")" : ""
                )));
            }
        });
    }
    
    private void handleInfo(Player player, String idString) {
        try {
            int id = Integer.parseInt(idString);
            
            plugin.getDataManager().getReport(id).thenAccept(report -> {
                if (report == null) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        plugin.getConfig().getString("messages.report-not-found").replace("%id%", idString)));
                    return;
                }
                
                player.sendMessage(MessageUtils.color("&6=== Информация о жалобе #" + report.getId() + " ==="));
                player.sendMessage(MessageUtils.color("&7Жалобщик: &f" + report.getReporterName()));
                player.sendMessage(MessageUtils.color("&7Нарушитель: &f" + report.getAccusedName()));
                player.sendMessage(MessageUtils.color("&7Причина: &f" + getReasonName(report.getReason())));
                
                if (report.getDetails() != null && !report.getDetails().isEmpty()) {
                    player.sendMessage(MessageUtils.color("&7Детали: &f" + report.getDetails()));
                }
                
                String statusColor = getStatusColor(report.getStatus());
                player.sendMessage(MessageUtils.color("&7Статус: " + statusColor + report.getStatus()));
                
                if (report.getModeratorName() != null) {
                    player.sendMessage(MessageUtils.color("&7Модератор: &f" + report.getModeratorName()));
                }
                
                if (report.getResolutionComment() != null) {
                    player.sendMessage(MessageUtils.color("&7Комментарий: &f" + report.getResolutionComment()));
                }
            });
        } catch (NumberFormatException e) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&cНеверный номер жалобы."));
        }
    }
    
    private void handleTake(Player player, String idString) {
        try {
            int id = Integer.parseInt(idString);
            
            plugin.getDataManager().getReport(id).thenAccept(report -> {
                if (report == null) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        plugin.getConfig().getString("messages.report-not-found").replace("%id%", idString)));
                    return;
                }
                
                if (!report.isNew()) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        "&cЭта жалоба уже взята в работу или закрыта."));
                    return;
                }
                
                plugin.getDataManager().updateReportStatus(
                    id, 
                    "IN_PROGRESS", 
                    player.getUniqueId(), 
                    player.getName(), 
                    "Взят в работу"
                ).thenAccept(success -> {
                    if (success) {
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&aЖалоба #" + id + " взята в работу."));
                        
                        notifyReporters(report, player.getName(), "взята в работу");
                    } else {
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&cНе удалось взять жалобу в работу."));
                    }
                });
            });
        } catch (NumberFormatException e) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&cНеверный номер жалобы."));
        }
    }
    
    private void handleResolve(Player player, String idString, String comment) {
        try {
            int id = Integer.parseInt(idString);
            
            plugin.getDataManager().getReport(id).thenAccept(report -> {
                if (report == null) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        plugin.getConfig().getString("messages.report-not-found").replace("%id%", idString)));
                    return;
                }
                
                plugin.getDataManager().updateReportStatus(
                    id, 
                    "RESOLVED", 
                    player.getUniqueId(), 
                    player.getName(), 
                    comment.isEmpty() ? "Решена" : comment
                ).thenAccept(success -> {
                    if (success) {
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&aЖалоба #" + id + " решена."));
                        
                        notifyReporters(report, player.getName(), "решена");
                    } else {
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&cНе удалось решить жалобу."));
                    }
                });
            });
        } catch (NumberFormatException e) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&cНеверный номер жалобы."));
        }
    }
    
    private void handleReject(Player player, String idString, String comment) {
        try {
            int id = Integer.parseInt(idString);
            
            plugin.getDataManager().getReport(id).thenAccept(report -> {
                if (report == null) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        plugin.getConfig().getString("messages.report-not-found").replace("%id%", idString)));
                    return;
                }
                
                plugin.getDataManager().updateReportStatus(
                    id, 
                    "REJECTED", 
                    player.getUniqueId(), 
                    player.getName(), 
                    comment.isEmpty() ? "Отклонена" : comment
                ).thenAccept(success -> {
                    if (success) {
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&aЖалоба #" + id + " отклонена."));
                        
                        notifyReporters(report, player.getName(), "отклонена");
                    } else {
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&cНе удалось отклонить жалобу."));
                    }
                });
            });
        } catch (NumberFormatException e) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&cНеверный номер жалобы."));
        }
    }
    
    private void showHelp(Player player) {
        player.sendMessage(MessageUtils.color("&6=== Команды жалоб ==="));
        player.sendMessage(MessageUtils.color("&e/reports &7- Открыть GUI с жалобами"));
        player.sendMessage(MessageUtils.color("&e/reports list &7- Показать список жалоб"));
        player.sendMessage(MessageUtils.color("&e/reports info <id> &7- Информация о жалобе"));
        player.sendMessage(MessageUtils.color("&e/reports take <id> &7- Взять жалобу в работу"));
        player.sendMessage(MessageUtils.color("&e/reports resolve <id> [комментарий] &7- Решить жалобу"));
        player.sendMessage(MessageUtils.color("&e/reports reject <id> [причина] &7- Отклонить жалобу"));
        player.sendMessage(MessageUtils.color("&e/reports reload &7- Перезагрузить конфиг"));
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
    
    private void notifyReporters(Report report, String moderatorName, String action) {
        Player reporter = Bukkit.getPlayer(report.getReporterUuid());
        if (reporter != null && reporter.isOnline()) {
            reporter.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                "&eВаша жалоба #" + report.getId() + " была " + action + " модератором &f" + moderatorName));
        }
    }
}
