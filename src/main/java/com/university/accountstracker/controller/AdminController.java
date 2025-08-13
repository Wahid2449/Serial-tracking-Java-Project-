package com.university.accountstracker.controller;

import com.university.accountstracker.model.QueueSerials;
import com.university.accountstracker.service.SerialService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final SerialService serialService;
    private final SimpMessagingTemplate messagingTemplate;

    public AdminController(SerialService serialService, SimpMessagingTemplate messagingTemplate) {
        this.serialService = serialService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping
    public String adminPage(Model model) {
        model.addAttribute("currentSerials", serialService.getCurrentQueueSerials());
        model.addAttribute("queueTypes", QueueSerials.QueueType.values());
        return "admin";
    }

    @PostMapping("/serial/next")
    public String nextSerial(@RequestParam("queueType") String queueTypeStr,
                             RedirectAttributes redirectAttributes) {
        try {
            QueueSerials.QueueType queueType = QueueSerials.QueueType.valueOf(queueTypeStr.toUpperCase());
            serialService.incrementSerial(queueType);
            messagingTemplate.convertAndSend("/topic/serials", serialService.getCurrentQueueSerials());
            redirectAttributes.addFlashAttribute("message", formatQueueName(queueType) + " serial incremented!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Invalid queue type specified.");
        }
        return "redirect:/admin";
    }

    @PostMapping("/serial/set")
    public String setSerial(@RequestParam("queueType") String queueTypeStr,
                            @RequestParam("serialValue") int serial,
                            RedirectAttributes redirectAttributes) {
        try {
            QueueSerials.QueueType queueType = QueueSerials.QueueType.valueOf(queueTypeStr.toUpperCase());
            if (serial >= 0) {
                serialService.setSerial(queueType, serial);
                messagingTemplate.convertAndSend("/topic/serials", serialService.getCurrentQueueSerials());
                redirectAttributes.addFlashAttribute("message", formatQueueName(queueType) + " serial set to " + serial + "!");
            } else {
                redirectAttributes.addFlashAttribute("error", "Serial must be non-negative.");
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Invalid queue type specified.");
        }
        return "redirect:/admin";
    }

    @PostMapping("/serial/reset-all")
    public String resetAllSerials(RedirectAttributes redirectAttributes) {
        serialService.resetAllSerials();
        messagingTemplate.convertAndSend("/topic/serials", serialService.getCurrentQueueSerials());
        redirectAttributes.addFlashAttribute("message", "All serials reset to 0.");
        return "redirect:/admin";
    }

    private String formatQueueName(QueueSerials.QueueType queueType) {
        if (queueType == QueueSerials.QueueType.TUITION_FEE) {
            return "Tuition Fee";
        } else if (queueType == QueueSerials.QueueType.HALL_FEE) {
            return "Hall Fee";
        } else if (queueType == QueueSerials.QueueType.CLEARANCE) {
            return "Clearance";
        }
        return "Unknown Queue";
    }
}
