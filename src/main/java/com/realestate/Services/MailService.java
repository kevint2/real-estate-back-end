package com.realestate.Services;

import com.realestate.websiteMethods.PublicWebsiteDto.CareerRequest;
import com.realestate.websiteMethods.PublicWebsiteDto.ContactRequest;
import com.realestate.websiteMethods.PublicWebsiteDto.PropertyInquiryRequest;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.notify-email}")
    private String notifyEmail;

    public void sendVerificationEmail(String toEmail, String rawToken, String fullName) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(toEmail);
        helper.setSubject("Verify your account");

        String verifyLink = baseUrl + "/verify?token=" + rawToken;

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>Welcome, " + HtmlUtils.htmlEscape(fullName) + "!</h2>" +
                        "<p>Thank you for registering. Please click the button below to verify your email address and activate your account.</p>" +
                        "<a href='" + verifyLink + "' style='display:inline-block;padding:12px 24px;background-color:#7e2023;color:#fff;text-decoration:none;border-radius:4px;margin:16px 0;'>Verify My Account</a>" +
                        "<p style='color:#888;font-size:13px;'>This link will expire in 1 hour. If you did not create an account, please ignore this email.</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void send2FACode(String toEmail, String fullName, String code) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(toEmail);
        helper.setSubject("Your verification code â€” realestate");

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>Hello, " + HtmlUtils.htmlEscape(fullName) + "</h2>" +
                        "<p>Your two-factor authentication code is:</p>" +
                        "<div style='text-align:center;margin:24px 0;'>" +
                        "<span style='font-size:40px;font-weight:bold;letter-spacing:12px;color:#7e2023;'>" +
                        HtmlUtils.htmlEscape(code) +
                        "</span>" +
                        "</div>" +
                        "<p>This code expires in <strong>5 minutes</strong>. Do not share it with anyone.</p>" +
                        "<p style='color:#888;font-size:13px;'>If you did not request this code, someone may be trying to access your account. Please change your password immediately.</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendNewRegistrationNotification(String adminName, String adminEmail, String agencyName, String agencyEmail) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(notifyEmail);
        helper.setSubject("New Registration â€” Pending Verification");

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>New Registration Received</h2>" +
                        "<p>A new admin and agency have registered. Their account is <strong>pending email verification</strong>.</p>" +
                        "<table style='width:100%;border-collapse:collapse;margin-top:16px;'>" +
                        "<tr><td style='padding:8px;font-weight:bold;width:40%;'>Admin Name</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(adminName) + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Admin Email</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(adminEmail) + "</td></tr>" +
                        "<tr><td style='padding:8px;font-weight:bold;'>Agency Name</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(agencyName) + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Agency Email</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(agencyEmail) + "</td></tr>" +
                        "<tr><td style='padding:8px;font-weight:bold;'>Status</td><td style='padding:8px;color:#e67e22;font-weight:bold;'>Pending Verification</td></tr>" +
                        "</table>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }


    public void sendAgentSetupEmail(String toEmail, String setupToken, String fullName) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(toEmail);
        helper.setSubject("You have been invited to IMREAL Estate");

        String setupLink = baseUrl + "/agent-setup?token=" + setupToken;

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>Welcome, " + HtmlUtils.htmlEscape(fullName) + "!</h2>" +
                        "<p>You have been added as an agent. Click the button below to set your password and activate your account.</p>" +
                        "<a href='" + setupLink + "' style='display:inline-block;padding:12px 24px;background-color:#7e2023;color:#fff;text-decoration:none;border-radius:4px;margin:16px 0;'>Set Up My Account</a>" +
                        "<p style='color:#888;font-size:13px;'>This link will expire in 24 hours. If you did not expect this invitation, please ignore this email.</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendPasswordResetEmail(String toEmail, String rawToken, String firstName) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(toEmail);
        helper.setSubject("Reset your password â€” realestate");
        String resetLink = baseUrl + "/reset-password?token=" + rawToken;

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>Hello, " + HtmlUtils.htmlEscape(firstName) + "</h2>" +
                        "<p>We received a request to reset your password. Click the button below to choose a new one.</p>" +
                        "<a href='" + resetLink + "' style='display:inline-block;padding:12px 24px;background-color:#7e2023;color:#fff;text-decoration:none;border-radius:4px;margin:16px 0;'>Reset Password</a>" +
                        "<p style='color:#888;font-size:13px;'>This link expires in 1 hour. If you did not request a reset, ignore this email â€” your password will not change.</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendDemoRequest(String agency, String agencyEmail, String teamSize) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo("web@intermedia.al");
        helper.setSubject("Demo Request â€” " + agency);

        String html = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; margin: auto;">
                    <h2 style="color: #1a1a2e;">New Demo Request</h2>
                    <table style="width: 100%; border-collapse: collapse;">
                        <tr>
                            <td style="padding: 8px; font-weight: bold;">Agency</td>
                            <td style="padding: 8px;">""" + agency + """
                    </td>
                </tr>
                <tr style="background: #f5f5f5;">
                    <td style="padding: 8px; font-weight: bold;">Email</td>
                    <td style="padding: 8px;">""" + agencyEmail + """
                    </td>
                </tr>
                <tr>
                    <td style="padding: 8px; font-weight: bold;">Team Size</td>
                    <td style="padding: 8px;">""" + teamSize + """
                            </td>
                        </tr>
                    </table>
                </div>
                """;

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendContactEmail(ContactRequest req, String agencyEmail) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(agencyEmail);
        helper.setReplyTo(req.getEmail());
        helper.setSubject("Contact Form: " + HtmlUtils.htmlEscape(req.getSubject()));

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>New Contact Message</h2>" +
                        "<table style='width:100%;border-collapse:collapse;margin-top:16px;'>" +
                        "<tr><td style='padding:8px;font-weight:bold;width:30%;'>Name</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getName()) + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Email</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getEmail()) + "</td></tr>" +
                        "<tr><td style='padding:8px;font-weight:bold;'>Phone</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getPhone() != null ? req.getPhone() : "â€”") + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Subject</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getSubject()) + "</td></tr>" +
                        "</table>" +
                        "<div style='margin-top:24px;padding:16px;background:#f9f9f9;border-radius:6px;'>" +
                        "<p style='font-weight:bold;margin-bottom:8px;'>Message</p>" +
                        "<p style='line-height:1.7;'>" + HtmlUtils.htmlEscape(req.getMessage()).replace("\n", "<br>") + "</p>" +
                        "</div>" +
                        "<p style='color:#888;font-size:12px;margin-top:24px;'>Reply directly to this email to respond to " + HtmlUtils.htmlEscape(req.getName()) + ".</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendPropertyInquiryEmail(PropertyInquiryRequest req, String propertyTitle, String agentEmail) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(agentEmail);
        helper.setReplyTo(req.getEmail());
        helper.setSubject("New Inquiry â€” " + HtmlUtils.htmlEscape(propertyTitle));

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>New Property Inquiry</h2>" +
                        "<p>A visitor submitted an inquiry for <strong>" + HtmlUtils.htmlEscape(propertyTitle) + "</strong>.</p>" +
                        "<table style='width:100%;border-collapse:collapse;margin-top:16px;'>" +
                        "<tr><td style='padding:8px;font-weight:bold;width:30%;'>Name</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getFirstName() + " " + req.getLastName()) + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Email</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getEmail()) + "</td></tr>" +
                        "<tr><td style='padding:8px;font-weight:bold;'>Phone</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getPhone() != null ? req.getPhone() : "â€”") + "</td></tr>" +
                        "</table>" +
                        (req.getMessage() != null && !req.getMessage().isBlank() ?
                                "<div style='margin-top:24px;padding:16px;background:#f9f9f9;border-radius:6px;'>" +
                                        "<p style='font-weight:bold;margin-bottom:8px;'>Message</p>" +
                                        "<p style='line-height:1.7;'>" + HtmlUtils.htmlEscape(req.getMessage()).replace("\n", "<br>") + "</p>" +
                                        "</div>" : "") +
                        "<p style='color:#888;font-size:12px;margin-top:24px;'>Reply directly to this email to respond to the client.</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendCareerEmail(CareerRequest req, String agencyEmail) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(agencyEmail);
        helper.setReplyTo(req.getEmail());
        helper.setSubject("Agent Application: " + HtmlUtils.htmlEscape(req.getName()));

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>New Agent Application</h2>" +
                        "<table style='width:100%;border-collapse:collapse;margin-top:16px;'>" +
                        "<tr><td style='padding:8px;font-weight:bold;width:30%;'>Name</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getName()) + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Email</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getEmail()) + "</td></tr>" +
                        "<tr><td style='padding:8px;font-weight:bold;'>Phone</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getPhone() != null ? req.getPhone() : "â€”") + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>City</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getCity() != null ? req.getCity() : "â€”") + "</td></tr>" +
                        "<tr><td style='padding:8px;font-weight:bold;'>Experience</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getExperience() != null ? req.getExperience() : "â€”") + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Languages</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(req.getLanguages() != null ? req.getLanguages() : "â€”") + "</td></tr>" +
                        "</table>" +
                        "<div style='margin-top:24px;padding:16px;background:#f9f9f9;border-radius:6px;'>" +
                        "<p style='font-weight:bold;margin-bottom:8px;'>About</p>" +
                        "<p style='line-height:1.7;'>" + HtmlUtils.htmlEscape(req.getMessage() != null ? req.getMessage() : "â€”").replace("\n", "<br>") + "</p>" +
                        "</div>" +
                        "<p style='color:#888;font-size:12px;margin-top:24px;'>Reply directly to this email to respond to " + HtmlUtils.htmlEscape(req.getName()) + ".</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendTicketConfirmation(String toEmail, String ticketId, String category) throws MessagingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(toEmail);
        helper.setSubject("Your ticket was submitted! [" + ticketId + "]");

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>realestate Support</h2>" +
                        "<p>We'll get back to you as soon as possible.</p>" +
                        "<table style='width:100%;border-collapse:collapse;margin-top:16px;'>" +
                        "<tr><td style='padding:8px;font-weight:bold;width:40%;'>Ticket ID</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(ticketId) + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Category</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(category) + "</td></tr>" +
                        "</table>" +
                        "<p style='margin-top:24px;'>Best regards,<br/>The realestate Team</p>" +
                        "</div></body></html>";

        helper.setText(html, true);
        mailSender.send(message);
    }

    public void sendTicketNotification(String ticketId, String userEmail, String subject,
                                       String category, String description,
                                       org.springframework.web.multipart.MultipartFile attachment) throws MessagingException, java.io.IOException {
        MimeMessage message = mailSender.createMimeMessage();
        boolean hasAttachment = attachment != null && !attachment.isEmpty();
        MimeMessageHelper helper = new MimeMessageHelper(message, hasAttachment, "UTF-8");

        helper.setFrom(fromAddress);
        helper.setTo(notifyEmail);
        helper.setReplyTo(userEmail);
        helper.setSubject("[New Ticket " + ticketId + "] " + subject);

        String html =
                "<html><body style='font-family:Arial,sans-serif;color:#333;'>" +
                        "<div style='max-width:500px;margin:auto;padding:30px;border:1px solid #e0e0e0;border-radius:8px;'>" +
                        "<h2>New Support Ticket â€” " + HtmlUtils.htmlEscape(ticketId) + "</h2>" +
                        "<table style='width:100%;border-collapse:collapse;margin-top:16px;'>" +
                        "<tr><td style='padding:8px;font-weight:bold;width:30%;'>From</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(userEmail) + "</td></tr>" +
                        "<tr style='background:#f9f9f9;'><td style='padding:8px;font-weight:bold;'>Subject</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(subject) + "</td></tr>" +
                        "<tr><td style='padding:8px;font-weight:bold;'>Category</td><td style='padding:8px;'>" + HtmlUtils.htmlEscape(category) + "</td></tr>" +
                        "</table>" +
                        "<div style='margin-top:24px;padding:16px;background:#f9f9f9;border-radius:6px;'>" +
                        "<p style='font-weight:bold;margin-bottom:8px;'>Description</p>" +
                        "<p style='line-height:1.7;'>" + HtmlUtils.htmlEscape(description).replace("\n", "<br>") + "</p>" +
                        "</div>" +
                        "<p style='color:#888;font-size:12px;margin-top:24px;'>Reply directly to this email to respond to " + HtmlUtils.htmlEscape(userEmail) + ".</p>" +
                        "</div></body></html>";

        helper.setText(html, true);

        if (hasAttachment) {
            helper.addAttachment(attachment.getOriginalFilename(), attachment);
        }

        mailSender.send(message);
    }

}
