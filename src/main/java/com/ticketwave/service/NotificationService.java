package com.ticketwave.service;

import com.ticketwave.entity.Booking;
import com.ticketwave.entity.Refund;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mailSender;

    public NotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendETicket(Booking booking) {
        String to = booking.getUser().getEmail();
        String subject = "Your E-Ticket | PNR: " + booking.getPnr();
        String body = buildETicketBody(booking);
        sendEmail(to, subject, body);
    }

    public void sendRefundConfirmation(Refund refund) {
        String to = refund.getPayment().getBooking().getUser().getEmail();
        String subject = "Refund Confirmation | Booking PNR: " + refund.getPayment().getBooking().getPnr();
        String body = "Dear " + refund.getPayment().getBooking().getUser().getUsername() + ",\n\n" +
                "Your refund of " + refund.getAmount() + " has been processed.\n" +
                "Policy Code: " + refund.getPolicyCode() + "\n\n" +
                "Thank you for using TicketWaveBooking.";
        sendEmail(to, subject, body);
    }

    public void sendBookingCancellation(Booking booking) {
        String to = booking.getUser().getEmail();
        String subject = "Booking Cancelled | PNR: " + booking.getPnr();
        String body = "Dear " + booking.getUser().getUsername() + ",\n\n" +
                "Your booking with PNR " + booking.getPnr() + " has been cancelled.\n\n" +
                "Thank you for using TicketWaveBooking.";
        sendEmail(to, subject, body);
    }

    private String buildETicketBody(Booking booking) {
        StringBuilder sb = new StringBuilder();
        sb.append("TicketWaveBooking - E-Ticket\n");
        sb.append("============================\n");
        sb.append("PNR: ").append(booking.getPnr()).append("\n");
        sb.append("Status: ").append(booking.getStatus()).append("\n");
        sb.append("Total Amount: ").append(booking.getTotalAmount()).append("\n\n");
        sb.append("Passengers & Seats:\n");
        booking.getItems().forEach(item -> sb.append("  - ")
                .append(item.getPassenger().getFullName())
                .append(" | Seat: ").append(item.getSeat().getSeatNumber())
                .append(" | Fare: ").append(item.getFare()).append("\n"));
        sb.append("\nSafe travels!");
        return sb.toString();
    }

    private void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            message.setFrom("noreply@ticketwave.com");
            mailSender.send(message);
            log.info("Email sent to {}: {}", to, subject);
        } catch (MailException e) {
            log.warn("Failed to send email to {}: {}", to, e.getMessage());
        }
    }
}
