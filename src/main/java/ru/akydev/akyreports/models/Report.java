package ru.akydev.akyreports.models;

import java.util.UUID;

public class Report {
    
    public enum Status {
        NEW("Новая"),
        IN_PROGRESS("В работе"),
        RESOLVED("Решена"),
        REJECTED("Отклонена");
        
        private final String displayName;
        
        Status(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public String getValue() {
            return name();
        }
    }
    
    private final int id;
    private final UUID reporterUuid;
    private final String reporterName;
    private final UUID accusedUuid;
    private final String accusedName;
    private final String reason;
    private final String details;
    private Status status;
    private UUID moderatorUuid;
    private String moderatorName;
    private final long createdAt;
    private long updatedAt;
    private String resolutionComment;
    
    public Report(int id, UUID reporterUuid, String reporterName, UUID accusedUuid, String accusedName, 
                  String reason, String details, Status status, UUID moderatorUuid, String moderatorName, 
                  long createdAt, long updatedAt, String resolutionComment) {
        this.id = id;
        this.reporterUuid = reporterUuid;
        this.reporterName = reporterName;
        this.accusedUuid = accusedUuid;
        this.accusedName = accusedName;
        this.reason = reason;
        this.details = details;
        this.status = status;
        this.moderatorUuid = moderatorUuid;
        this.moderatorName = moderatorName;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.resolutionComment = resolutionComment;
    }
    
    public Report(UUID reporterUuid, String reporterName, UUID accusedUuid, String accusedName, 
                  String reason, String details) {
        this(-1, reporterUuid, reporterName, accusedUuid, accusedName, reason, details, Status.NEW, null, null, 
             System.currentTimeMillis(), System.currentTimeMillis(), null);
    }
    
    public int getId() {
        return id;
    }
    
    public UUID getReporterUuid() {
        return reporterUuid;
    }
    
    public String getReporterName() {
        return reporterName;
    }
    
    public UUID getAccusedUuid() {
        return accusedUuid;
    }
    
    public String getAccusedName() {
        return accusedName;
    }
    
    public String getReason() {
        return reason;
    }
    
    public String getDetails() {
        return details;
    }
    
    public Status getStatus() {
        return status;
    }
    
    public void setStatus(Status status) {
        this.status = status;
        this.updatedAt = System.currentTimeMillis();
    }
    
    public UUID getModeratorUuid() {
        return moderatorUuid;
    }
    
    public void setModeratorUuid(UUID moderatorUuid) {
        this.moderatorUuid = moderatorUuid;
    }
    
    public String getModeratorName() {
        return moderatorName;
    }
    
    public void setModeratorName(String moderatorName) {
        this.moderatorName = moderatorName;
    }
    
    public long getCreatedAt() {
        return createdAt;
    }
    
    public long getUpdatedAt() {
        return updatedAt;
    }
    
    public String getResolutionComment() {
        return resolutionComment;
    }
    
    public void setResolutionComment(String resolutionComment) {
        this.resolutionComment = resolutionComment;
        this.updatedAt = System.currentTimeMillis();
    }
    
    public boolean isNew() {
        return status == Status.NEW;
    }
    
    public boolean isInProgress() {
        return status == Status.IN_PROGRESS;
    }
    
    public boolean isResolved() {
        return status == Status.RESOLVED;
    }
    
    public boolean isRejected() {
        return status == Status.REJECTED;
    }
    
    public boolean isActive() {
        return status == Status.NEW || status == Status.IN_PROGRESS;
    }
    
    @Override
    public String toString() {
        return "Report{" +
                "id=" + id +
                ", reporterName='" + reporterName + '\'' +
                ", accusedName='" + accusedName + '\'' +
                ", reason='" + reason + '\'' +
                ", status=" + status.getDisplayName() +
                '}';
    }
}
