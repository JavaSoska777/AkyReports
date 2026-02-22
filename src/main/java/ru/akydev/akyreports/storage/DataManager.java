package ru.akydev.akyreports.storage;

import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.models.Report;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DataManager {
    private final AkyReports plugin;
    private File dataFile;
    private FileConfiguration data;
    private int nextReportId = 1;
    
    public DataManager(AkyReports plugin) {
        this.plugin = plugin;
        setupDataFile();
    }
    
    private void setupDataFile() {
        dataFile = new File(plugin.getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            plugin.saveResource("data.yml", false);
        }
        data = YamlConfiguration.loadConfiguration(dataFile);
        nextReportId = data.getInt("next-id", 1);
    }
    
    private void saveData() {
        try {
            data.set("next-id", nextReportId);
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save data: " + e.getMessage());
        }
    }
    
    public CompletableFuture<Integer> createReport(Report report) {
        return CompletableFuture.supplyAsync(() -> {
            int id = nextReportId++;
            
            String path = "reports." + id;
            data.set(path + ".reporter-uuid", report.getReporterUuid().toString());
            data.set(path + ".reporter-name", report.getReporterName());
            data.set(path + ".accused-uuid", report.getAccusedUuid().toString());
            data.set(path + ".accused-name", report.getAccusedName());
            data.set(path + ".reason", report.getReason());
            data.set(path + ".details", report.getDetails());
            data.set(path + ".status", report.getStatus().name());
            data.set(path + ".created-at", report.getCreatedAt());
            data.set(path + ".updated-at", report.getUpdatedAt());
            
            addHistoryEntry(id, "CREATE", report.getReporterUuid(), report.getReporterName(), null);
            saveData();
            
            return id;
        });
    }
    
    public CompletableFuture<List<Report>> getActiveReports() {
        return CompletableFuture.supplyAsync(() -> {
            List<Report> reports = new ArrayList<>();
            if (data.contains("reports")) {
                data.getConfigurationSection("reports").getKeys(false).stream()
                    .map(Integer::parseInt)
                    .map(this::getReportSync)
                    .filter(Objects::nonNull)
                    .filter(Report::isNew)
                    .sorted(Comparator.comparingLong(Report::getCreatedAt))
                    .forEach(reports::add);
            }
            return reports;
        });
    }
    
    public CompletableFuture<List<Report>> getPlayerReports(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<Report> reports = new ArrayList<>();
            if (data.contains("reports")) {
                data.getConfigurationSection("reports").getKeys(false).stream()
                    .map(Integer::parseInt)
                    .map(this::getReportSync)
                    .filter(Objects::nonNull)
                    .filter(report -> report.getReporterUuid().equals(playerUuid))
                    .sorted(Comparator.comparingLong(Report::getCreatedAt).reversed())
                    .forEach(reports::add);
            }
            return reports;
        });
    }
    
    public CompletableFuture<Integer> getActiveReportCount(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            if (!data.contains("reports")) return 0;
            
            return (int) data.getConfigurationSection("reports").getKeys(false).stream()
                .map(Integer::parseInt)
                .map(this::getReportSync)
                .filter(Objects::nonNull)
                .filter(report -> report.getReporterUuid().equals(playerUuid))
                .filter(report -> report.isNew() || report.isInProgress())
                .count();
        });
    }
    
    public CompletableFuture<Boolean> hasActiveReport(UUID reporterUuid, UUID accusedUuid) {
        return CompletableFuture.supplyAsync(() -> {
            if (!data.contains("reports")) return false;
            
            return data.getConfigurationSection("reports").getKeys(false).stream()
                .map(Integer::parseInt)
                .map(this::getReportSync)
                .filter(Objects::nonNull)
                .anyMatch(report -> 
                    report.getReporterUuid().equals(reporterUuid) && 
                    report.getAccusedUuid().equals(accusedUuid) &&
                    (report.isNew() || report.isInProgress())
                );
        });
    }
    
    public CompletableFuture<Report> getReport(int id) {
        return CompletableFuture.supplyAsync(() -> getReportSync(id));
    }
    
    private Report getReportSync(int id) {
        String path = "reports." + id;
        if (!data.contains(path)) return null;
        
        return new Report(
            id,
            UUID.fromString(data.getString(path + ".reporter-uuid")),
            data.getString(path + ".reporter-name"),
            UUID.fromString(data.getString(path + ".accused-uuid")),
            data.getString(path + ".accused-name"),
            data.getString(path + ".reason"),
            data.getString(path + ".details"),
            Report.Status.valueOf(data.getString(path + ".status")),
            data.getString(path + ".moderator-uuid") != null ? UUID.fromString(data.getString(path + ".moderator-uuid")) : null,
            data.getString(path + ".moderator-name"),
            data.getLong(path + ".created-at"),
            data.getLong(path + ".updated-at"),
            data.getString(path + ".resolution-comment")
        );
    }
    
    public CompletableFuture<Boolean> updateReportStatus(int id, String status, UUID moderatorUuid, String moderatorName, String comment) {
        return CompletableFuture.supplyAsync(() -> {
            String path = "reports." + id;
            if (!data.contains(path)) return false;
            
            data.set(path + ".status", status);
            data.set(path + ".moderator-uuid", moderatorUuid.toString());
            data.set(path + ".moderator-name", moderatorName);
            data.set(path + ".resolution-comment", comment);
            data.set(path + ".updated-at", System.currentTimeMillis());
            
            String action = status.equals("IN_PROGRESS") ? "TAKE" : status.equals("RESOLVED") ? "RESOLVE" : "REJECT";
            addHistoryEntry(id, action, moderatorUuid, moderatorName, comment);
            
            saveData();
            return true;
        });
    }
    
    public CompletableFuture<Boolean> cancelReport(int id, UUID reporterUuid) {
        return getReport(id).thenCompose(report -> {
            if (report == null || !report.getReporterUuid().equals(reporterUuid) || !report.isNew()) {
                return CompletableFuture.completedFuture(false);
            }
            
            return updateReportStatus(id, "REJECTED", reporterUuid, 
                Bukkit.getOfflinePlayer(reporterUuid).getName(), "Cancelled by reporter");
        });
    }
    
    private void addHistoryEntry(int reportId, String action, UUID actorUuid, String actorName, String comment) {
        String path = "reports." + reportId + ".history";
        List<Map<String, Object>> history = new ArrayList<>();
        
        if (data.contains(path)) {
            history = (List<Map<String, Object>>) data.getList(path);
        }
        
        Map<String, Object> entry = new HashMap<>();
        entry.put("action", action);
        entry.put("actor-uuid", actorUuid.toString());
        entry.put("actor-name", actorName);
        entry.put("comment", comment);
        entry.put("timestamp", System.currentTimeMillis());
        
        history.add(entry);
        data.set(path, history);
    }
    
    public void close() {
        saveData();
    }
}
