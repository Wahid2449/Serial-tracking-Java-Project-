package com.university.accountstracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.university.accountstracker.model.DailyStatistics;
import com.university.accountstracker.model.QueueSerials;
import com.university.accountstracker.model.TimePrediction;
import com.university.accountstracker.repository.DailyStatisticsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class GeminiService {
    
    @Value("${gemini.api.key:}")
    private String geminiApiKey;
    
    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent}")
    private String geminiApiUrl;
    
    @Autowired
    private DailyStatisticsRepository dailyStatisticsRepository;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    private final WebClient webClient;
    
    // Constants for office hours and lunch break
    private static final int OFFICE_HOURS_START = 8; // 8 AM
    private static final int OFFICE_HOURS_END = 17; // 5 PM
    private static final int LUNCH_START_HOUR = 12;
    private static final int LUNCH_START_MINUTE = 50; // 12:50 PM
    private static final int LUNCH_END_HOUR = 14; // 2 PM
    private static final int LUNCH_END_MINUTE = 0;
    
    public GeminiService() {
        this.webClient = WebClient.builder().build();
    }
    
    public TimePrediction predictTimeWithAI(int currentSerial, int userSerial, QueueSerials.QueueType queueType) {
        try {
            // Get historical data for better predictions
            List<DailyStatistics> historicalData = getHistoricalData(queueType);
            
            // Build the prompt for Gemini
            String prompt = buildPredictionPrompt(currentSerial, userSerial, queueType, historicalData);
            
            // Call Gemini API
            String response = callGeminiAPI(prompt);
            
            // Parse the response
            return parseGeminiResponse(response, currentSerial, userSerial);
            
        } catch (Exception e) {
            System.err.println("AI prediction failed: " + e.getMessage());
            return fallbackPrediction(currentSerial, userSerial);
        }
    }
    
    private List<DailyStatistics> getHistoricalData(QueueSerials.QueueType queueType) {
        LocalDate today = LocalDate.now();
        LocalDate weekAgo = today.minusDays(7);
        return dailyStatisticsRepository.findByDateBetweenAndQueueType(weekAgo, today, queueType);
    }
    
    private String buildPredictionPrompt(int currentSerial, int userSerial, QueueSerials.QueueType queueType, 
                                       List<DailyStatistics> historicalData) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are an AI assistant helping to predict queue wait times for a university accounts office. ");
        prompt.append("Please analyze the following data and provide a JSON response with time prediction details.\n\n");
        
        prompt.append("Current Situation:\n");
        prompt.append("- Current serial: ").append(currentSerial).append("\n");
        prompt.append("- User's serial: ").append(userSerial).append("\n");
        prompt.append("- Queue type: ").append(queueType).append("\n");
        prompt.append("- Current time: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).append("\n");
        
        prompt.append("\nOffice Hours:\n");
        prompt.append("- Start: 8:00 AM\n");
        prompt.append("- End: 5:00 PM\n");
        prompt.append("- Lunch break: 12:50 PM - 2:00 PM\n");
        
        if (!historicalData.isEmpty()) {
            prompt.append("\nHistorical Data (last 7 days):\n");
            for (DailyStatistics stats : historicalData) {
                prompt.append("- Date: ").append(stats.getDate())
                      .append(", Processed: ").append(stats.getTotalSerialsProcessed())
                      .append(", Avg time per serial: ").append(stats.getAverageTimePerSerialMinutes()).append(" minutes\n");
            }
        }
        
        prompt.append("\nPlease provide a JSON response with the following structure:\n");
        prompt.append("{\n");
        prompt.append("  \"estimatedTime\": \"2024-01-15T14:30:00\",\n");
        prompt.append("  \"isToday\": true,\n");
        prompt.append("  \"message\": \"Estimated completion time: Jan 15, 2024 at 2:30 PM\",\n");
        prompt.append("  \"estimatedMinutes\": 45,\n");
        prompt.append("  \"crossesLunchBreak\": false,\n");
        prompt.append("  \"confidence\": \"high\",\n");
        prompt.append("  \"reasoning\": \"Based on historical data showing average 3 minutes per person\"\n");
        prompt.append("}\n\n");
        
        prompt.append("Consider factors like:\n");
        prompt.append("1. Historical processing times\n");
        prompt.append("2. Office hours and lunch break impact\n");
        prompt.append("3. Queue type differences\n");
        prompt.append("4. Current time of day\n");
        prompt.append("5. Whether completion will be today or tomorrow\n");
        
        return prompt.toString();
    }
    
    private String callGeminiAPI(String prompt) {
        if (geminiApiKey == null || geminiApiKey.isEmpty()) {
            throw new RuntimeException("Gemini API key not configured");
        }
        
        try {
            String requestBody = objectMapper.writeValueAsString(new GeminiRequest(prompt));
            
            return webClient.post()
                    .uri(geminiApiUrl + "?key=" + geminiApiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (Exception e) {
            throw new RuntimeException("Gemini API call failed: " + e.getMessage(), e);
        }
    }
    
    private TimePrediction parseGeminiResponse(String response, int currentSerial, int userSerial) {
        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode candidates = rootNode.get("candidates");
            
            if (candidates != null && candidates.isArray() && candidates.size() > 0) {
                JsonNode content = candidates.get(0).get("content");
                if (content != null) {
                    JsonNode parts = content.get("parts");
                    if (parts != null && parts.isArray() && parts.size() > 0) {
                        String text = parts.get(0).get("text").asText();
                        
                        // Extract JSON from the response text
                        int jsonStart = text.indexOf("{");
                        int jsonEnd = text.lastIndexOf("}") + 1;
                        if (jsonStart >= 0 && jsonEnd > jsonStart) {
                            String jsonText = text.substring(jsonStart, jsonEnd);
                            JsonNode predictionNode = objectMapper.readTree(jsonText);
                            
                            return createTimePredictionFromJson(predictionNode);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to parse Gemini response: " + e.getMessage());
        }
        
        return fallbackPrediction(currentSerial, userSerial);
    }
    
    private TimePrediction createTimePredictionFromJson(JsonNode predictionNode) {
        try {
            LocalDateTime estimatedTime = LocalDateTime.parse(
                predictionNode.get("estimatedTime").asText(),
                DateTimeFormatter.ISO_LOCAL_DATE_TIME
            );
            
            boolean isToday = predictionNode.get("isToday").asBoolean();
            String message = predictionNode.get("message").asText();
            int estimatedMinutes = predictionNode.get("estimatedMinutes").asInt();
            boolean crossesLunchBreak = predictionNode.get("crossesLunchBreak").asBoolean();
            String confidence = predictionNode.get("confidence").asText();
            String reasoning = predictionNode.get("reasoning").asText();
            
            return new TimePrediction(estimatedTime, isToday, message, estimatedMinutes, 
                                    crossesLunchBreak, confidence, reasoning);
        } catch (Exception e) {
            System.err.println("Failed to create TimePrediction from JSON: " + e.getMessage());
            return fallbackPrediction(0, 0);
        }
    }
    
    private TimePrediction fallbackPrediction(int currentSerial, int userSerial) {
        if (userSerial <= currentSerial) {
            return new TimePrediction(
                LocalDateTime.now(),
                true,
                "Your turn is now or has passed!",
                0,
                false,
                "low",
                "Fallback calculation"
            );
        }
        
        int peopleAhead = userSerial - currentSerial;
        int estimatedMinutes = peopleAhead * 5; // 5 minutes per person
        LocalDateTime estimatedTime = LocalDateTime.now().plusMinutes(estimatedMinutes);
        
        boolean isToday = estimatedTime.toLocalDate().equals(LocalDate.now());
        boolean crossesLunch = crossesLunchBreak(estimatedTime);
        
        String message = "Estimated completion time: " + 
                        estimatedTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a"));
        
        if (crossesLunch) {
            message += " (Note: This time falls during lunch break 12:50 PM - 2:00 PM)";
        }
        
        if (!isToday) {
            message += " (Contact tomorrow as it's outside office hours)";
        }
        
        return new TimePrediction(
            estimatedTime,
            isToday,
            message,
            estimatedMinutes,
            crossesLunch,
            "low",
            "Fallback calculation due to AI service unavailability"
        );
    }
    
    public void updateDailyStatistics(QueueSerials.QueueType queueType, int serialsProcessed, long timeMinutes) {
        LocalDate today = LocalDate.now();
        
        DailyStatistics stats = dailyStatisticsRepository.findByDateAndQueueType(today, queueType)
                .orElse(new DailyStatistics(today, queueType));
        
        // Update statistics
        stats.setTotalSerialsProcessed(stats.getTotalSerialsProcessed() + serialsProcessed);
        
        // Calculate new average time
        if (timeMinutes > 0) {
            double currentAvg = stats.getAverageTimePerSerialMinutes();
            int totalProcessed = stats.getTotalSerialsProcessed();
            double newAvg = ((currentAvg * (totalProcessed - serialsProcessed)) + timeMinutes) / totalProcessed;
            stats.setAverageTimePerSerialMinutes(newAvg);
        }
        
        dailyStatisticsRepository.save(stats);
    }
    
    private boolean crossesLunchBreak(LocalDateTime time) {
        LocalTime timeOfDay = time.toLocalTime();
        LocalTime lunchStart = LocalTime.of(LUNCH_START_HOUR, LUNCH_START_MINUTE);
        LocalTime lunchEnd = LocalTime.of(LUNCH_END_HOUR, LUNCH_END_MINUTE);
        
        return timeOfDay.isAfter(lunchStart) && timeOfDay.isBefore(lunchEnd);
    }
    
    private String formatTime(LocalDateTime time) {
        return time.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a"));
    }
    
    // Inner classes for Gemini API request structure
    private static class GeminiRequest {
        private Content[] contents;
        
        public GeminiRequest(String prompt) {
            this.contents = new Content[]{new Content(prompt)};
        }
        
        public Content[] getContents() {
            return contents;
        }
        
        public void setContents(Content[] contents) {
            this.contents = contents;
        }
    }
    
    private static class Content {
        private Part[] parts;
        
        public Content(String text) {
            this.parts = new Part[]{new Part(text)};
        }
        
        public Part[] getParts() {
            return parts;
        }
        
        public void setParts(Part[] parts) {
            this.parts = parts;
        }
    }
    
    private static class Part {
        private String text;
        
        public Part(String text) {
            this.text = text;
        }
        
        public String getText() {
            return text;
        }
        
        public void setText(String text) {
            this.text = text;
        }
    }
}
