package ru.akydev.akyreports.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.akydev.akyreports.AkyReports;
import ru.akydev.akyreports.models.Report;
import ru.akydev.akyreports.utils.MessageUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReportGUI implements Listener {
    
    private final AkyReports plugin;
    private final List<Report> reports;
    private final Inventory inventory;
    private UUID viewerUuid;
    
    public ReportGUI(AkyReports plugin, List<Report> reports) {
        this.plugin = plugin;
        this.reports = new ArrayList<>(reports);
        this.inventory = createInventory();
        this.viewerUuid = null;
    }
    
    private Inventory createInventory() {
        int size = Math.min(54, ((reports.size() + 8) / 9) * 9);
        Inventory inv = Bukkit.createInventory(null, size, MessageUtils.color("&6Активные жалобы"));
        
        for (int i = 0; i < reports.size() && i < 54; i++) {
            Report report = reports.get(i);
            ItemStack item = createReportItem(report);
            inv.setItem(i, item);
        }
        
        return inv;
    }
    
    private ItemStack createReportItem(Report report) {
        ItemStack item = new ItemStack(getMaterialForStatus(report.getStatus()));
        ItemMeta meta = item.getItemMeta();
        
        if (meta != null) {
            String statusColor = getStatusColor(report.getStatus());
            meta.setDisplayName(MessageUtils.color(statusColor + "Жалоба #" + report.getId()));
            
            List<String> lore = new ArrayList<>();
            lore.add(MessageUtils.color("&7Жалобщик: &f" + report.getReporterName()));
            lore.add(MessageUtils.color("&7Нарушитель: &f" + report.getAccusedName()));
            lore.add(MessageUtils.color("&7Причина: &f" + getReasonName(report.getReason())));
            
            if (report.getDetails() != null && !report.getDetails().isEmpty()) {
                lore.add(MessageUtils.color("&7Детали: &f" + report.getDetails()));
            }
            
            lore.add(MessageUtils.color("&7Статус: " + statusColor + report.getStatus().name()));
            lore.add(MessageUtils.color("&7Создана: &f" + formatTime(report.getCreatedAt())));
            
            if (report.getModeratorName() != null) {
                lore.add(MessageUtils.color("&7Модератор: &f" + report.getModeratorName()));
            }
            
            lore.add("");
            lore.add(MessageUtils.color("&aЛКМ - Детали"));
            lore.add(MessageUtils.color("&eПКМ - Меню действий"));
            
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        
        return item;
    }
    
    private static Material getMaterialForStatus(Report.Status status) {
        switch (status) {
            case NEW: return Material.YELLOW_WOOL;
            case IN_PROGRESS: return Material.LIGHT_BLUE_WOOL;
            case RESOLVED: return Material.LIME_WOOL;
            case REJECTED: return Material.RED_WOOL;
            default: return Material.PAPER;
        }
    }
    
    private static String getStatusColor(Report.Status status) {
        switch (status) {
            case NEW: return "&e";
            case IN_PROGRESS: return "&b";
            case RESOLVED: return "&a";
            case REJECTED: return "&c";
            default: return "&f";
        }
    }
    
    private static String formatTime(long timestamp) {
        java.util.Date date = new java.util.Date(timestamp);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm");
        return sdf.format(date);
    }
    
    private String getReasonName(String reason) {
        return plugin.getConfig().getString("reasons." + reason + ".name", reason);
    }
    
    public void open(Player player) {
        if (player == null) return;
        
        this.viewerUuid = player.getUniqueId();
        player.openInventory(inventory);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        
        Player player = (Player) event.getWhoClicked();
        
        if (!player.getUniqueId().equals(viewerUuid)) return;
        if (!event.getInventory().equals(inventory)) return;
        
        event.setCancelled(true);
        
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        
        String itemName = clicked.getItemMeta().getDisplayName();
        if (itemName == null) return;
        
        if (itemName.contains("Жалоба #")) {
            String idString = itemName.replaceAll("[^0-9]", "");
            try {
                int id = Integer.parseInt(idString);
                Report report = findReportById(id);
                if (report != null) {
                    showReportDetails(player, report);
                }
            } catch (NumberFormatException e) {
                player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + "&cНеверный ID жалобы."));
            }
        }
    }
    
    private Report findReportById(int id) {
        for (Report report : reports) {
            if (report.getId() == id) {
                return report;
            }
        }
        return null;
    }
    
    private void showReportDetails(Player player, Report report) {
        player.closeInventory();
        
        Inventory detailsInv = Bukkit.createInventory(null, 27, MessageUtils.color("&6Детали жалобы #" + report.getId()));
        
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.setDisplayName(MessageUtils.color("&eИнформация о жалобе"));
        
        List<String> lore = new ArrayList<>();
        lore.add(MessageUtils.color("&7ID: &f" + report.getId()));
        lore.add(MessageUtils.color("&7Жалобщик: &f" + report.getReporterName()));
        lore.add(MessageUtils.color("&7Нарушитель: &f" + report.getAccusedName()));
        lore.add(MessageUtils.color("&7Причина: &f" + getReasonName(report.getReason())));
        
        if (report.getDetails() != null && !report.getDetails().isEmpty()) {
            lore.add(MessageUtils.color("&7Детали: &f" + report.getDetails()));
        }
        
        String statusColor = getStatusColor(report.getStatus());
        lore.add(MessageUtils.color("&7Статус: " + statusColor + report.getStatus().name()));
        lore.add(MessageUtils.color("&7Создана: &f" + formatTime(report.getCreatedAt())));
        
        if (report.getModeratorName() != null) {
            lore.add(MessageUtils.color("&7Модератор: &f" + report.getModeratorName()));
        }
        
        if (report.getResolutionComment() != null) {
            lore.add(MessageUtils.color("&7Решение: &f" + report.getResolutionComment()));
        }
        
        infoMeta.setLore(lore);
        info.setItemMeta(infoMeta);
        detailsInv.setItem(13, info);
        
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setDisplayName(MessageUtils.color("&cНазад"));
        back.setItemMeta(backMeta);
        detailsInv.setItem(26, back);
        
        player.openInventory(detailsInv);
        Bukkit.getPluginManager().registerEvents(new ReportDetailsListener(plugin, report), plugin);
    }
    
    private static class ReportDetailsListener implements Listener {
        private final AkyReports plugin;
        private final Report report;
        
        public ReportDetailsListener(AkyReports plugin, Report report) {
            this.plugin = plugin;
            this.report = report;
        }
        
        @EventHandler
        public void onInventoryClick(InventoryClickEvent event) {
            if (!(event.getWhoClicked() instanceof Player)) return;
            
            Player player = (Player) event.getWhoClicked();
            ItemStack clicked = event.getCurrentItem();
            
            if (clicked == null || !clicked.hasItemMeta()) return;
            
            String itemName = clicked.getItemMeta().getDisplayName();
            if (itemName != null && itemName.contains("Назад")) {
                event.setCancelled(true);
                player.closeInventory();
                return;
            }
            
            if (report.isNew() && player.hasPermission("akyreports.mod.take")) {
                if (itemName != null && itemName.contains("Информация")) {
                    event.setCancelled(true);
                    handleTakeReport(player, report);
                    return;
                }
            }
            
            if (player.hasPermission("akyreports.mod.resolve")) {
                if (itemName != null && itemName.contains("Информация")) {
                    event.setCancelled(true);
                    handleResolveReport(player, report);
                    return;
                }
            }
            
            if (player.hasPermission("akyreports.mod.reject")) {
                if (itemName != null && itemName.contains("Информация")) {
                    event.setCancelled(true);
                    handleRejectReport(player, report);
                    return;
                }
            }
        }
        
        private void handleTakeReport(Player player, Report report) {
            plugin.getDataManager().updateReportStatus(
                report.getId(), 
                "IN_PROGRESS", 
                player.getUniqueId(), 
                player.getName(), 
                "Взят в работу через GUI"
            ).thenAccept(success -> {
                if (success) {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        "&aЖалоба #" + report.getId() + " взята в работу."));
                } else {
                    player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                        "&cНе удалось взять жалобу в работу."));
                }
            });
        }
        
        private void handleResolveReport(Player player, Report report) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                "&eВведите комментарий к решению в чате:"));
        }
        
        private void handleRejectReport(Player player, Report report) {
            player.sendMessage(MessageUtils.color(plugin.getConfig().getString("messages.prefix") + 
                "&eВведите причину отклонения в чате:"));
        }
    }
}
