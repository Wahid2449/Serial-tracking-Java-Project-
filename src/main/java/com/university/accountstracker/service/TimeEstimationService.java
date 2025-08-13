package com.university.accountstracker.service;

import com.university.accountstracker.model.QueueSerials;
import com.university.accountstracker.model.TimePrediction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Service
public class TimeEstimationService {
    
    @Autowired
    private GeminiService geminiService;
    
    private static final int AVERAGE_MINUTES_PER_PERSON = 5;
    private static final int OFFICE_HOURS_START = 8; // 8 AM
    private static final int OFFICE_HOURS_END = 17; // 5 PM
    private static final int LUNCH_START_HOUR = 12;
    private static final int LUNCH_START_MINUTE = 50; // 12:50 PM
    private static final int LUNCH_END_HOUR = 14; // 2 PM
    private static final int LUNCH_END_MINUTE = 0;
    
    public String calculateEstimatedTimeWithDate(int currentSerial, int userSerial) {
        return calculateEstimatedTimeWithDate(currentSerial, userSerial, null);
    }
    
    public String calculateEstimatedTimeWithDate(int currentSerial, int userSerial, QueueSerials.QueueType queueType) {
        if (userSerial <= currentSerial) {
            return "Your turn is now or has passed!";
        }
        
        // Use AI-powered prediction if queue type is provided
        if (queueType != null) {
            try {
                TimePrediction prediction = geminiService.predictTimeWithAI(currentSerial, userSerial, queueType);
                return formatPredictionMessage(prediction);
            } catch (Exception e) {
                // Fallback to basic calculation if AI fails
                System.err.println("AI prediction failed, using fallback: " + e.getMessage());
            }
        }
        
        // Basic calculation as fallback
        int peopleAhead = userSerial - currentSerial;
        int estimatedMinutes = peopleAhead * AVERAGE_MINUTES_PER_PERSON;
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime estimatedTime = now.plusMinutes(estimatedMinutes);
        
        // Check if estimated time is within office hours
        LocalTime estimatedTimeOfDay = estimatedTime.toLocalTime();
        
        if (estimatedTimeOfDay.isBefore(LocalTime.of(OFFICE_HOURS_START, 0)) || 
            estimatedTimeOfDay.isAfter(LocalTime.of(OFFICE_HOURS_END, 0))) {
            return "Estimated completion time: " + estimatedTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")) + 
                   " (Contact tomorrow as it's outside office hours)";
        }
        
        // Check if it crosses lunch break
        if (crossesLunchBreak(estimatedTime)) {
            return "Estimated completion time: " + estimatedTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")) + 
                   " (Note: This time falls during lunch break 12:50 PM - 2:00 PM)";
        }
        
        return "Estimated completion time: " + estimatedTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a"));
    }
    
    public TimePrediction getDetailedPrediction(int currentSerial, int userSerial, QueueSerials.QueueType queueType) {
        if (userSerial <= currentSerial) {
            return new TimePrediction(
                LocalDateTime.now(),
                true,
                "Your turn is now or has passed!",
                0,
                false,
                "high",
                "No wait time needed"
            );
        }
        
        try {
            return geminiService.predictTimeWithAI(currentSerial, userSerial, queueType);
        } catch (Exception e) {
            // Fallback to basic calculation
            int peopleAhead = userSerial - currentSerial;
            int estimatedMinutes = peopleAhead * AVERAGE_MINUTES_PER_PERSON;
            LocalDateTime estimatedTime = LocalDateTime.now().plusMinutes(estimatedMinutes);
            
            return new TimePrediction(
                estimatedTime,
                estimatedTime.toLocalDate().equals(LocalDateTime.now().toLocalDate()),
                "Basic calculation: " + estimatedTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")),
                estimatedMinutes,
                crossesLunchBreak(estimatedTime),
                "low",
                "Fallback calculation due to AI service unavailability"
            );
        }
    }
    
    private String formatPredictionMessage(TimePrediction prediction) {
        StringBuilder message = new StringBuilder();
        message.append("Estimated completion time: ").append(prediction.getEstimatedTime().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")));
        
        if (prediction.isCrossesLunchBreak()) {
            message.append(" (Note: This time falls during lunch break 12:50 PM - 2:00 PM)");
        }
        
        if (!prediction.isToday()) {
            message.append(" (Contact tomorrow as it's outside office hours)");
        }
        
        return message.toString();
    }
    
    private boolean crossesLunchBreak(LocalDateTime estimatedTime) {
        LocalTime time = estimatedTime.toLocalTime();
        LocalTime lunchStart = LocalTime.of(LUNCH_START_HOUR, LUNCH_START_MINUTE);
        LocalTime lunchEnd = LocalTime.of(LUNCH_END_HOUR, LUNCH_END_MINUTE);
        
        return time.isAfter(lunchStart) && time.isBefore(lunchEnd);
    }
}
