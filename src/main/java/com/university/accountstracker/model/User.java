package com.university.accountstracker.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
public class User {
 
//     @Column(nullable = false)
// private boolean otpVerified = false;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(unique = true)
    private String email;

    private Integer tuitionSerial;
    private Integer hallSerial;
    private Integer clearanceSerial;

    private String otp; // 🔐 New field for OTP
    // private boolean otpVerified = false; // ✅ Verified or not

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role")
    private Set<String> roles = new HashSet<>();

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
private boolean otpVerified = false;


    private boolean enabled = true;

    // Constructors
    public User() {}

    public User(String username, String password, String email, String... roles) {
        this.username = username;
        this.password = password;
        this.email = email;
        for (String role : roles) {
            this.roles.add(role);
        }
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Set<String> getRoles() { return roles; }
    public void setRoles(Set<String> roles) { this.roles = roles; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Integer getTuitionSerial() { return tuitionSerial; }
    public void setTuitionSerial(int tuitionSerial) { this.tuitionSerial = tuitionSerial; }

    public Integer getHallSerial() { return hallSerial; }
    public void setHallSerial(int hallSerial) { this.hallSerial = hallSerial; }

    public Integer getClearanceSerial() { return clearanceSerial; }
    public void setClearanceSerial(int clearanceSerial) { this.clearanceSerial = clearanceSerial; }

    public String getOtp() { return otp; }
    public void setOtp(String otp) { this.otp = otp; }

    public boolean isOtpVerified() { return otpVerified; }
    public void setOtpVerified(boolean otpVerified) { this.otpVerified = otpVerified; }
}
