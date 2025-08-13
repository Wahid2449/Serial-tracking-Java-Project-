package com.university.accountstracker.service;

import com.university.accountstracker.model.QueueSerials;
import com.university.accountstracker.model.User;
import com.university.accountstracker.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class SerialService {

    private final AtomicInteger tuitionFeeSerial = new AtomicInteger(0);
    private final AtomicInteger hallFeeSerial = new AtomicInteger(0);
    private final AtomicInteger clearanceSerial = new AtomicInteger(0);

    private final SimpMessagingTemplate messagingTemplate;
    private final UserRepository userRepository;
    private final GeminiService geminiService;
    
    // Track processing times for statistics
    private final Map<QueueSerials.QueueType, LocalDateTime> lastProcessedTime = new HashMap<>();
    private final Map<QueueSerials.QueueType, Integer> dailyProcessedCount = new HashMap<>();

    @Autowired
    public SerialService(SimpMessagingTemplate messagingTemplate, UserRepository userRepository, GeminiService geminiService) {
        this.messagingTemplate = messagingTemplate;
        this.userRepository = userRepository;
        this.geminiService = geminiService;
        
        // Initialize daily processed count
        dailyProcessedCount.put(QueueSerials.QueueType.TUITION_FEE, 0);
        dailyProcessedCount.put(QueueSerials.QueueType.HALL_FEE, 0);
        dailyProcessedCount.put(QueueSerials.QueueType.CLEARANCE, 0);
    }

    public QueueSerials getCurrentQueueSerials() {
        return new QueueSerials(
            tuitionFeeSerial.get(),
            hallFeeSerial.get(),
            clearanceSerial.get()
        );
    }

    public void incrementSerial(QueueSerials.QueueType queueType) {
        LocalDateTime now = LocalDateTime.now();
        
        // Update statistics
        updateProcessingStatistics(queueType, now);
        
        switch (queueType) {
            case TUITION_FEE -> tuitionFeeSerial.incrementAndGet();
            case HALL_FEE -> hallFeeSerial.incrementAndGet();
            case CLEARANCE -> clearanceSerial.incrementAndGet();
        }
        broadcastSerialNumbers();
    }
    
    private void updateProcessingStatistics(QueueSerials.QueueType queueType, LocalDateTime currentTime) {
        LocalDateTime lastTime = lastProcessedTime.get(queueType);
        
        if (lastTime != null) {
            long minutesDiff = java.time.Duration.between(lastTime, currentTime).toMinutes();
            if (minutesDiff > 0) {
                geminiService.updateDailyStatistics(queueType, 1, minutesDiff);
            }
        }
        
        lastProcessedTime.put(queueType, currentTime);
        dailyProcessedCount.put(queueType, dailyProcessedCount.get(queueType) + 1);
    }

    public void setSerial(QueueSerials.QueueType queueType, int serial) {
        if (serial < 0) return;

        switch (queueType) {
            case TUITION_FEE -> tuitionFeeSerial.set(serial);
            case HALL_FEE -> hallFeeSerial.set(serial);
            case CLEARANCE -> clearanceSerial.set(serial);
        }
        broadcastSerialNumbers();
    }

    public void resetAllSerials() {
        tuitionFeeSerial.set(0);
        hallFeeSerial.set(0);
        clearanceSerial.set(0);
        
        // Reset daily processed counts
        dailyProcessedCount.put(QueueSerials.QueueType.TUITION_FEE, 0);
        dailyProcessedCount.put(QueueSerials.QueueType.HALL_FEE, 0);
        dailyProcessedCount.put(QueueSerials.QueueType.CLEARANCE, 0);
        
        // Clear last processed times
        lastProcessedTime.clear();
        
        System.out.println("All serials reset at " + LocalTime.now(ZoneId.of("Asia/Dhaka")));
        broadcastSerialNumbers();
    }

    public void broadcastSerialNumbers() {
        QueueSerials currentSerials = getCurrentQueueSerials();
        messagingTemplate.convertAndSend("/topic/serials", currentSerials);
        System.out.println("Broadcasting serials: " + currentSerials);
    }

    @Scheduled(cron = "0 0 0 * * ?", zone = "Asia/Dhaka")
    public void scheduledDailyReset() {
        System.out.println("Executing scheduled daily reset at " + LocalTime.now(ZoneId.of("Asia/Dhaka")));
        resetAllSerials();
    }

    public boolean setStudentSerial(String username, String type, int serial) {
        Optional<User> optionalUser = userRepository.findByUsername(username);
        if (optionalUser.isPresent()) {
            User user = optionalUser.get();

            switch (type.toLowerCase()) {
                case "tuition" -> user.setTuitionSerial(serial);
                case "hall" -> user.setHallSerial(serial);
                case "clearance" -> user.setClearanceSerial(serial);
                default -> { return false; }
            }

            userRepository.save(user);
            return true;
        }
        return false;
    }
    
    public int getDailyProcessedCount(QueueSerials.QueueType queueType) {
        return dailyProcessedCount.getOrDefault(queueType, 0);
    }
    
    public Map<QueueSerials.QueueType, Integer> getDailyProcessedCounts() {
        return new HashMap<>(dailyProcessedCount);
    }
}
