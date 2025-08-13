package com.university.accountstracker.controller;

import com.university.accountstracker.model.QueueSerials;
import com.university.accountstracker.model.TimePrediction;
import com.university.accountstracker.model.User;
import com.university.accountstracker.service.SerialService;
import com.university.accountstracker.service.EmailService;
import com.university.accountstracker.service.DatabaseStudentStorageService;
import com.university.accountstracker.service.TimeEstimationService;
import com.university.accountstracker.repository.UserRepository;

import java.util.Optional;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final SerialService serialService;
    private final EmailService emailService;
    private final DatabaseStudentStorageService studentStorageService;
    private final UserRepository userRepository;
    private final TimeEstimationService timeEstimationService;
    
    public ApiController(SerialService serialService, EmailService emailService, DatabaseStudentStorageService studentStorageService, UserRepository userRepository, TimeEstimationService timeEstimationService) {
        this.serialService = serialService;
        this.emailService = emailService;
        this.studentStorageService = studentStorageService;
        this.userRepository = userRepository;
        this.timeEstimationService = timeEstimationService;
    }

    @GetMapping("/serials")
    public ResponseEntity<QueueSerials> getCurrentSerials() {
        QueueSerials currentSerials = serialService.getCurrentQueueSerials();
        return ResponseEntity.ok(currentSerials);
    }

    @GetMapping("/user-serials")
    public ResponseEntity<User> getUserSerials(Principal principal) {
        try {
            String username = principal.getName();
            Optional<User> userOpt = userRepository.findByUsername(username);
            
            if (!userOpt.isPresent()) {
                userOpt = userRepository.findByEmail(username);
            }
            
            if (userOpt.isPresent()) {
                return ResponseEntity.ok(userOpt.get());
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/estimated-time")
    public ResponseEntity<String> getEstimatedTime(@RequestParam String queueType, 
                                                   @RequestParam int currentSerial, 
                                                   @RequestParam int userSerial) {
        try {
            QueueSerials.QueueType queueTypeEnum = parseQueueType(queueType);
            String estimatedTime = timeEstimationService.calculateEstimatedTimeWithDate(currentSerial, userSerial, queueTypeEnum);
            return ResponseEntity.ok(estimatedTime);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error calculating time");
        }
    }
    
    @GetMapping("/detailed-prediction")
    public ResponseEntity<TimePrediction> getDetailedPrediction(@RequestParam String queueType, 
                                                               @RequestParam int currentSerial, 
                                                               @RequestParam int userSerial) {
        try {
            QueueSerials.QueueType queueTypeEnum = parseQueueType(queueType);
            TimePrediction prediction = timeEstimationService.getDetailedPrediction(currentSerial, userSerial, queueTypeEnum);
            return ResponseEntity.ok(prediction);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }
    
    @GetMapping("/daily-statistics")
    public ResponseEntity<Object> getDailyStatistics() {
        try {
            return ResponseEntity.ok(serialService.getDailyProcessedCounts());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }
    
    private QueueSerials.QueueType parseQueueType(String queueType) {
        return switch (queueType.toLowerCase()) {
            case "tuition" -> QueueSerials.QueueType.TUITION_FEE;
            case "hall" -> QueueSerials.QueueType.HALL_FEE;
            case "clearance" -> QueueSerials.QueueType.CLEARANCE;
            default -> QueueSerials.QueueType.TUITION_FEE;
        };
    }

//     @PostMapping("/api/setSerial")
// // @ResponseBody
// //public ResponseEntity<String> setSerial(@RequestParam String type, @RequestParam int serial, Principal principal)
// public ResponseEntity<String> setSerial(@RequestParam String type, @RequestParam int serial, Principal principal) {
//     String username = principal.getName();
//     boolean success = serialService.setStudentSerial(username, type, serial);
//     if (success) {
//         return ResponseEntity.ok("Serial updated");
//     } else {
//         return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to update serial");
//     }
// }

 @PostMapping("/setSerial")
    public ResponseEntity<String> setSerial(@RequestParam String type, @RequestParam int serial, Principal principal) {
        String username = principal.getName();
        boolean success = serialService.setStudentSerial(username, type, serial);
        if (success) {
            return ResponseEntity.ok("Serial updated");
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to update serial");
        }
    }

    @PostMapping("/sendNotification")
    public ResponseEntity<String> sendNotification(@RequestParam String queueType, 
                                                   @RequestParam int currentSerial, 
                                                   @RequestParam int targetSerial,
                                                   Principal principal) {
        try {
            String username = principal.getName();
            Optional<User> userOpt = userRepository.findByUsername(username);
            
            // If not found by username, try by email (in case username is different from email)
            if (!userOpt.isPresent()) {
                userOpt = userRepository.findByEmail(username);
            }
            
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                String userEmail = user.getEmail();
                emailService.sendQueueNotificationEmail(userEmail, queueType, currentSerial, targetSerial);
                return ResponseEntity.ok("Email notification sent successfully");
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to send email notification: " + e.getMessage());
        }
    }
}
