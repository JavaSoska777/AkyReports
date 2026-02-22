package ru.akydev.akyreports.database;

import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.models.Report;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {
    
    private final AkyReports plugin;
    
    public DatabaseManager(AkyReports plugin) {
        this.plugin = plugin;
    }
    
    public boolean initialize() {
        plugin.getLogger().info("DatabaseManager is deprecated. Using DataManager instead.");
        return true;
    }
    
    public CompletableFuture<Integer> createReport(Report report) {
        return CompletableFuture.supplyAsync(() -> -1);
    }
    
    public CompletableFuture<List<Report>> getActiveReports() {
        return CompletableFuture.supplyAsync(ArrayList::new);
    }
    
    public CompletableFuture<List<Report>> getPlayerReports(UUID playerUuid) {
        return CompletableFuture.supplyAsync(ArrayList::new);
    }
    
    public CompletableFuture<Integer> getActiveReportCount(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> 0);
    }
    
    public CompletableFuture<Boolean> hasActiveReport(UUID reporterUuid, UUID accusedUuid) {
        return CompletableFuture.supplyAsync(() -> false);
    }
    
    public CompletableFuture<Report> getReport(int id) {
        return CompletableFuture.supplyAsync(() -> null);
    }
    
    public CompletableFuture<Boolean> updateReportStatus(int id, String status, UUID moderatorUuid, String moderatorName, String comment) {
        return CompletableFuture.supplyAsync(() -> false);
    }
    
    public CompletableFuture<Boolean> cancelReport(int id, UUID reporterUuid) {
        return CompletableFuture.supplyAsync(() -> false);
    }
    
    public void close() {
    }
}
