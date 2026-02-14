package com.ecommerce.users.Service.Impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailSendService {

    @Autowired
    private JavaMailSender mailSender;

    public void sendOtpEmail(String to, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Your One-Time Password (OTP) for login verification to E-commerce Platform");
        message.setText("Your OTP is: " + otp + "\nIt is valid for 3 minutes.\n If you did not request this, please ignore this email. \n Please do not share this OTP with anyone for security reasons.\n\n This is a system-generated email, please do not reply.");
        mailSender.send(message);
    }
}
