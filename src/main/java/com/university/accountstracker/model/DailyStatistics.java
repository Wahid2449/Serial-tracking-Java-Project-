package com.university.accountstracker.model;

import com.university.accountstracker.model.QueueSerials.QueueType;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_statistics")
public class DailyStatistics {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "date", nullable = false)
    private LocalDate date;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "queue_type", nullable = false)
    private QueueType queueType;
    
    @Column(name = "total_serials_processed")
    private Integer totalSerialsProcessed = 0;
    
    @Column(name = "average_time_per_serial_minutes")
    private Double averageTimePerSerialMinutes = 0.0;
    
    @Column(name = "peak_hour_start")
    private Integer peakHourStart;
    
    @Column(name = "peak_hour_end")
    private Integer peakHourEnd;
    
    @Column(name = "lunch_break_impact_minutes")
    private Integer lunchBreakImpactMinutes = 0;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    public DailyStatistics() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
    
    public DailyStatistics(LocalDate date, QueueType queueType) {
        this();
        this.date = date;
        this.queueType = queueType;
    }
    
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public LocalDate getDate() {
        return date;
    }
    
    public void setDate(LocalDate date) {
        this.date = date;
    }
    
    public QueueType getQueueType() {
        return queueType;
    }
    
    public void setQueueType(QueueType queueType) {
        this.queueType = queueType;
    }
    
    public Integer getTotalSerialsProcessed() {
        return totalSerialsProcessed;
    }
    
    public void setTotalSerialsProcessed(Integer totalSerialsProcessed) {
        this.totalSerialsProcessed = totalSerialsProcessed;
    }
    
    public Double getAverageTimePerSerialMinutes() {
        return averageTimePerSerialMinutes;
    }
    
    public void setAverageTimePerSerialMinutes(Double averageTimePerSerialMinutes) {
        this.averageTimePerSerialMinutes = averageTimePerSerialMinutes;
    }
    
    public Integer getPeakHourStart() {
        return peakHourStart;
    }
    
    public void setPeakHourStart(Integer peakHourStart) {
        this.peakHourStart = peakHourStart;
    }
    
    public Integer getPeakHourEnd() {
        return peakHourEnd;
    }
    
    public void setPeakHourEnd(Integer peakHourEnd) {
        this.peakHourEnd = peakHourEnd;
    }
    
    public Integer getLunchBreakImpactMinutes() {
        return lunchBreakImpactMinutes;
    }
    
    public void setLunchBreakImpactMinutes(Integer lunchBreakImpactMinutes) {
        this.lunchBreakImpactMinutes = lunchBreakImpactMinutes;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
