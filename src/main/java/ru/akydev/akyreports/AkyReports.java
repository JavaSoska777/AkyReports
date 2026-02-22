package ru.akydev.akyreports;

import org.bukkit.plugin.java.JavaPlugin;
import ru.akydev.akyreports.commands.ReportCommand;
import ru.akydev.akyreports.commands.ReportsCommand;
import ru.akydev.akyreports.database.DatabaseManager;
import ru.akydev.akyreports.gui.GUIManager;
import ru.akydev.akyreports.listeners.ReportListener;
import ru.akydev.akyreports.placeholder.AkyReportsExpansion;
import ru.akydev.akyreports.storage.DataManager;

public final class AkyReports extends JavaPlugin {
    private DatabaseManager databaseManager;
    private DataManager dataManager;
    private GUIManager guiManager;
    
    @Override
    public void onEnable() {
        saveDefaultConfig();
        
        dataManager = new DataManager(this);
        databaseManager = new DatabaseManager(this);
        
        if (!databaseManager.initialize()) {
            getLogger().severe("Не удалось инициализировать базу данных. Отключение плагина.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        
        guiManager = new GUIManager(this);
        
        getCommand("report").setExecutor(new ReportCommand(this));
        getCommand("reports").setExecutor(new ReportsCommand(this));
        getServer().getPluginManager().registerEvents(new ReportListener(this), this);
        
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new AkyReportsExpansion(this).register();
            getLogger().info("PlaceholderAPI expansion registered!");
        }
        
        getLogger().info("AkyReports успешно загружен!");
    }
    
    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.close();
        }
        if (dataManager != null) {
            dataManager.close();
        }
        getLogger().info("AkyReports выключен.");
    }
    
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
    
    public DataManager getDataManager() {
        return dataManager;
    }
    
    public GUIManager getGuiManager() {
        return guiManager;
    }
}
