package com.university.accountstracker.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    private static final String OTP_CHARS = "0123456789";
    private static final int OTP_LENGTH = 6;

    // OTP generator
    public String generateOtp() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(OTP_LENGTH);
        for (int i = 0; i < OTP_LENGTH; i++) {
            sb.append(OTP_CHARS.charAt(random.nextInt(OTP_CHARS.length())));
        }
        return sb.toString();
    }

    // Send OTP to email
    public void sendOtpEmail(String toEmail, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Your DIU Account Tracker OTP Verification Code");
        message.setText("Dear Student,\n\nYour OTP code is: " + otp + "\n\nPlease enter this code to complete your signup.\n\nThank you,\nDIU Accounts Office");

        mailSender.send(message);
    }

    // Combine both if needed
    public String generateAndSendOtp(String toEmail) {
        String otp = generateOtp();
        sendOtpEmail(toEmail, otp);
        return otp;
    }

    // Send queue notification email
    public void sendQueueNotificationEmail(String toEmail, String queueType, int currentSerial, int targetSerial) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("DIU Accounts Alert - Your Queue Serial is Approaching!");
        message.setText("Dear Student,\n\n" +
                "Your " + queueType + " serial is approaching!\n\n" +
                "Current Serial: " + currentSerial + "\n" +
                "Your Target: " + targetSerial + "\n\n" +
                "Please be prepared to visit the accounts office when your turn comes.\n\n" +
                "Thank you,\nDIU Accounts Office");
        
        mailSender.send(message);
    }
}
