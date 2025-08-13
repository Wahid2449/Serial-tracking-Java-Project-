package com.university.accountstracker.repository;

import com.university.accountstracker.model.DailyStatistics;
import com.university.accountstracker.model.QueueSerials.QueueType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailyStatisticsRepository extends JpaRepository<DailyStatistics, Long> {
    
    Optional<DailyStatistics> findByDateAndQueueType(LocalDate date, QueueType queueType);
    
    List<DailyStatistics> findByDate(LocalDate date);
    
    List<DailyStatistics> findByQueueType(QueueType queueType);
    
    List<DailyStatistics> findByDateBetween(LocalDate startDate, LocalDate endDate);
    
    List<DailyStatistics> findByDateBetweenAndQueueType(LocalDate startDate, LocalDate endDate, QueueType queueType);
    
    @Query("SELECT AVG(ds.averageTimePerSerialMinutes) FROM DailyStatistics ds WHERE ds.queueType = :queueType")
    Double getAverageTimePerSerialForQueueType(@Param("queueType") QueueType queueType);
    
    @Query("SELECT AVG(ds.totalSerialsProcessed) FROM DailyStatistics ds WHERE ds.queueType = :queueType")
    Double getAverageSerialsProcessedPerDay(@Param("queueType") QueueType queueType);
}
