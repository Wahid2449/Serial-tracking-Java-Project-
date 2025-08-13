package com.university.accountstracker.controller;

import com.university.accountstracker.model.User;
import com.university.accountstracker.repository.UserRepository;
import com.university.accountstracker.service.EmailService;
import com.university.accountstracker.service.OtpService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class SignupController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private OtpService otpService;

    // Show signup form
    // @GetMapping("/signup")
    // public String showSignupForm() {
    //     return "signup";
    // }

    // Handle signup form submission and send OTP
    @PostMapping("/signup")
    public String sendOtp(@RequestParam String username,
                          @RequestParam String email,
                          @RequestParam String password,
                          Model model,
                          HttpSession session) {

        // Check if username or email is already registered
        if (userRepository.existsByUsername(username)) {
            model.addAttribute("error", "Username already exists!");
            return "signup";
        }

        if (userRepository.existsByEmail(email)) {
            model.addAttribute("error", "Email already registered!");
            return "signup";
        }

        // Generate OTP and send via email
        int otp = otpService.generateOtp(email);
        emailService.sendOtpEmail(email, String.valueOf(otp));

        // Store user details temporarily in session
        session.setAttribute("tempUsername", username);
        session.setAttribute("tempEmail", email);
        session.setAttribute("tempPassword", password);

        return "redirect:/verify-otp";
    }

    // Show OTP verification page
    @GetMapping("/verify-otp")
    public String showOtpPage() {
        return "verify-otp";
    }

    // Handle OTP form submission and finalize registration
    @PostMapping("/verify-otp")
    public String verifyOtp(@RequestParam String otpInput,
                            HttpSession session,
                            Model model) {

        // Retrieve temp user data from session
        String email = (String) session.getAttribute("tempEmail");
        String username = (String) session.getAttribute("tempUsername");
        String password = (String) session.getAttribute("tempPassword");

        if (email == null || username == null || password == null) {
            model.addAttribute("error", "Session expired. Please signup again.");
            return "signup";
        }

        // Validate OTP
        boolean isValid = otpService.validateOtp(email, otpInput);

        if (isValid) {
            // Save user and clean up session
            User user = new User(username, passwordEncoder.encode(password), email, "ROLE_STUDENT");
            userRepository.save(user);

            session.removeAttribute("tempEmail");
            session.removeAttribute("tempUsername");
            session.removeAttribute("tempPassword");
            otpService.clearOtp(email); // clear OTP from memory

            return "redirect:/login?success";
        } else {
            model.addAttribute("error", "Invalid OTP. Please try again.");
            return "verify-otp";
        }
    }
}
