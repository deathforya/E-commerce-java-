package com.ecommerce.marketplace.service;

import org.springframework.stereotype.Service;

@Service
public class EmailService {
    public void sendEmail(String to, String subject, String body) {
        System.out.println("--- SIMULATED EMAIL ---");
        System.out.println("To: " + to);
        System.out.println("Subject: " + subject);
        System.out.println("Body: " + body);
        System.out.println("-----------------------");
    }
    
    public void sendVerificationEmail(String email, String token) {
        sendEmail(email, "Verify your email", "Your verification token is: " + token);
    }
    
    public void sendApprovalEmail(String email) {
        sendEmail(email, "Account Approved", "Your seller account has been approved. You can now list products.");
    }
    
    public void sendRejectionEmail(String email, String reason) {
        sendEmail(email, "Account Rejected", "Your seller account was rejected. Reason: " + reason);
    }
}
