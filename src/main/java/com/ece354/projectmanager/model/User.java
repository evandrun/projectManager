package com.ece354.projectmanager.model;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class User {
    private static final int maxLoginAttempts = 5;
    private static final int lockoutTime = 15;

    protected String username;
    private byte[] salt; // random for every user 
    private byte[] passwordHash; // hashed password using PBKDF2 so the real pass is never stored
    private int failedLogins;
    private Instant lockoutEndTime = Instant.EPOCH;
    private List<Alert> alerts;

    public User(String username, String password)
    {
        this.username = username;
        setPassword(password);
        this.alerts = new ArrayList<>();
    }

    //makes a new salt and stores only the has of the password
    public void setPassword(String password) 
    {
        salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        passwordHash = hash(password, salt);
    }

    // true only if the user matches and password hashes to stored has
    public boolean login(String username, String password)
    {
    
        return this.username.equals(username) && password != null && MessageDigest.isEqual(passwordHash, hash(password, salt));
    }

    // true while account is locked
    public boolean isLocked(Instant now) {
        return lockoutEndTime.isAfter(now);
    }

    // NFR-3: counts a wrong password. Returns true if this one just locked the account.
    public boolean recordFailedLogin(Instant now) {
        failedLogins++;
        if (failedLogins >= maxLoginAttempts) {
            failedLogins = 0;
            lockoutEndTime = now.plus(lockoutTime, ChronoUnit.MINUTES);
            return true;
        }
        return false;
    }

    // called after a correct password
    public void resetFailedLogins() {
        failedLogins = 0;
    }

    // PBKDF2 runs SHA-256 600,000 times, so guessing passwords is slow for an attacker
    private static byte[] hash(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not hash password.", exception);
        } finally {
            spec.clearPassword();
        }
    }

    public String getUsername() { return username;}

    public String getUserDetails() {
        return "User: " + username;
    }

    public boolean isManager() {
        return false;
    }

    public List<Alert> getAlerts() { return alerts; }

    public void addAlert(String message) {
        alerts.add(new Alert(message));
    }

    public void displayAlerts() {
        System.out.println("Alerts for " + username);
        if(alerts.isEmpty()) {
            System.out.println("No alerts.");
            return;
        }
        for (Alert alert : alerts) {
            System.out.println(alert);
        }
    }
}   