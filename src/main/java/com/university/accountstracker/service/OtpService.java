package com.university.accountstracker.service;

import org.springframework.stereotype.Service;

import jakarta.persistence.Column;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
public class OtpService {

    private final Map<String, Integer> otpStorage = new HashMap<>();
    
    @Column(nullable = false)
private Boolean otpVerified = false;

    private final Random random = new Random();

    /**
     * Generates a 6-digit numeric OTP for the given email and stores it.
     * @param email User's email
     * @return The generated OTP
     */
    public int generateOtp(String email) {
        int otp = 100000 + random.nextInt(900000); // Ensures 6-digit OTP
        otpStorage.put(email, otp);
        return otp;
    }

    /**
     * Validates the OTP entered by the user.
     * @param email User's email
     * @param enteredOtp The OTP entered by the user
     * @return true if OTP matches; false otherwise
     */
    public boolean validateOtp(String email, String enteredOtp) {
        try {
            int otp = Integer.parseInt(enteredOtp);
            return otpStorage.containsKey(email) && otpStorage.get(email) == otp;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Clears the OTP after verification.
     * @param email User's email
     */
    public void clearOtp(String email) {
        otpStorage.remove(email);
    }
}
