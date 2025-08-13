package com.university.accountstracker.service;

import com.university.accountstracker.model.User;
import com.university.accountstracker.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import java.util.Optional;

@Service
public class DatabaseStudentStorageService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public DatabaseStudentStorageService(UserRepository userRepository, 
                                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email.toLowerCase());
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email.toLowerCase());
    }

    public User saveStudent(String email, String rawPassword) {
        if (!email.toLowerCase().endsWith("@diu.edu.bd")) {
            throw new IllegalArgumentException("Only @diu.edu.bd emails are allowed for signup.");
        }
        if (emailExists(email)) {
            throw new IllegalArgumentException("Email already registered.");
        }
        
        User newStudent = new User(
            email.toLowerCase(),
            passwordEncoder.encode(rawPassword),
            email.toLowerCase(),
            "ROLE_STUDENT"
        );
        
        return userRepository.save(newStudent);
    }
    
    public List<User> getAllStudents() {
        return userRepository.findAll();
    }
}