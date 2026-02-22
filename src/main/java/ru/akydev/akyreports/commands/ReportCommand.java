package ru.akydev.akyreports.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.models.Report;
import ru.akydev.akyreports.utils.MessageUtils;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class ReportCommand implements CommandExecutor {
    
    private final AkyReports plugin;
    
    public ReportCommand(AkyReports plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }
        
        Player player = (Player) sender;
        
        if (!player.hasPermission("akyreports.use")) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.no-permission")));
            return true;
        }
        
        if (args.length < 2) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                "&cИспользование: /report <игрок> <причина>"));
            return true;
        }
        
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                "&cИгрок не найден."));
            return true;
        }
        
        if (target.equals(player)) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                "&cНельзя подать жалобу на себя."));
            return true;
        }
        
        if (plugin.getConfig().getBoolean("settings.allow-report-staff", false) && 
            target.hasPermission("akyreports.staff")) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                "&cНельзя подать жалобу на персонал."));
            return true;
        }
        
        UUID reporterUuid = player.getUniqueId();
        UUID targetUuid = target.getUniqueId();
        
        plugin.getDataManager().hasActiveReport(reporterUuid, targetUuid).thenAccept(hasActive -> {
            if (hasActive) {
                player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                    "&cУ вас уже есть активная жалоба на этого игрока."));
                return;
            }
            
            plugin.getDataManager().getActiveReportCount(reporterUuid).thenAccept(count -> {
                int maxReports = plugin.getConfig().getInt("settings.max-active-reports", 3);
                if (count >= maxReports) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        "&cУ вас слишком много активных жалоб. Максимум: " + maxReports));
                    return;
                }
                
                long cooldownTime = plugin.getConfig().getLong("settings.report-cooldown", 60) * 1000;
                long lastReportTime = getLastReportTime(reporterUuid);
                long currentTime = System.currentTimeMillis();
                
                if (currentTime - lastReportTime < cooldownTime) {
                    long remainingTime = (cooldownTime - (currentTime - lastReportTime)) / 1000;
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        "&cПодождите " + remainingTime + " секунд перед следующей жалобой."));
                    return;
                }
                
                StringBuilder reasonBuilder = new StringBuilder();
                for (int i = 1; i < args.length; i++) {
                    if (i > 1) reasonBuilder.append(" ");
                    reasonBuilder.append(args[i]);
                }
                
                String reasonInput = reasonBuilder.toString();
                String reason = getReasonFromInput(reasonInput);
                String details = reason.equals("other") ? reasonInput.substring("other".length()).trim() : null;
                
                Report report = new Report(
                    player.getUniqueId(), 
                    player.getName(), 
                    target.getUniqueId(), 
                    target.getName(), 
                    reason, 
                    details
                );
                plugin.getDataManager().createReport(report).thenAccept(reportId -> {
                    if (reportId > 0) {
                        setLastReportTime(reporterUuid, System.currentTimeMillis());
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&aЖалоба #" + reportId + " была подана."));
                        
                        notifyStaff(reportId, player.getName(), target.getName(), reason);
                    } else {
                        player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                            "&cОшибка при подаче жалобы."));
                    }
                });
            });
        });
        
        return true;
    }
    
    private String getReasonFromInput(String input) {
        String lowerInput = input.toLowerCase();
        if (lowerInput.contains("чит") || lowerInput.contains("cheat") || lowerInput.contains("хак")) return "cheating";
        if (lowerInput.contains("гриф") || lowerInput.contains("grief") || lowerInput.contains("лом")) return "grief";
        if (lowerInput.contains("оскорб") || lowerInput.contains("мат") || lowerInput.contains("chat")) return "chat";
        if (lowerInput.contains("спам") || lowerInput.contains("spam")) return "spam";
        if (lowerInput.contains("реклам") || lowerInput.contains("advert")) return "advertisement";
        return "other";
    }
    
    private long getLastReportTime(UUID uuid) {
        return plugin.getConfig().getLong("cooldowns." + uuid.toString(), 0);
    }
    
    private void setLastReportTime(UUID uuid, long time) {
        plugin.getConfig().set("cooldowns." + uuid.toString(), time);
        plugin.saveConfig();
    }
    
    private void notifyStaff(int reportId, String reporterName, String targetName, String reason) {
        if (!plugin.getConfig().getBoolean("settings.notify-ingame", true)) return;
        
        String reasonName = plugin.getConfig().getString("reasons." + reason + ".name", reason);
        String message = MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
            "&eНовая жалоба #" + reportId + " от &f" + reporterName + 
            " &eна &f" + targetName + " &e- " + reasonName);
        
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("akyreports.staff")) {
                player.sendMessage(message);
            }
        }
    }
}
