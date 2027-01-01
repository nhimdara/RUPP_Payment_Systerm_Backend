package com.rupp.payment.service;

import com.rupp.payment.dto.response.NotificationResponse;
import com.rupp.payment.entity.*;
import com.rupp.payment.exception.ResourceNotFoundException;
import com.rupp.payment.repository.NotificationRepository;
import com.rupp.payment.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final StudentRepository studentRepository;

    public NotificationService(NotificationRepository notificationRepository, StudentRepository studentRepository) {
        this.notificationRepository = notificationRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional
    public void createPaymentAddedNotification(Student student, Payment payment, User actor) {
        String actorLabel = "Admin/Finance";
        if (actor != null && actor.getRole() != null) {
            actorLabel = actor.getRole() == Role.ROLE_ADMIN ? "Admin" : "Finance Staff";
        }

        String amountStr = "$" + payment.getTotalPaid().setScale(2, RoundingMode.HALF_UP);
        String method = payment.getDetails() != null && !payment.getDetails().isEmpty()
                ? payment.getDetails().get(0).getMethod()
                : "COUNTER";
        String ref = payment.getDetails() != null && !payment.getDetails().isEmpty()
                ? payment.getDetails().get(0).getTransactionRef()
                : "";

        boolean isConfirmed = payment.getStatus() == PaymentStatus.CONFIRMED;
        String title = isConfirmed
                ? "Payment Confirmed (" + amountStr + ")"
                : "New Payment Added (" + amountStr + ")";

        StringBuilder msg = new StringBuilder();
        if (isConfirmed) {
            msg.append(actorLabel).append(" recorded and confirmed your tuition payment of ")
                    .append(amountStr).append(" via ").append(method).append(".");
            if (payment.getReceipt() != null && payment.getReceipt().getReceiptNumber() != null) {
                msg.append(" Receipt: ").append(payment.getReceipt().getReceiptNumber()).append(".");
            }
        } else {
            msg.append(actorLabel).append(" added a payment of ")
                    .append(amountStr).append(" via ").append(method);
            if (!ref.isEmpty()) {
                msg.append(" (Ref: ").append(ref).append(")");
            }
            msg.append(". Status: ").append(payment.getStatus().name()).append(".");
        }

        Notification notification = new Notification(
                student,
                title,
                msg.toString(),
                NotificationCategory.PAYMENTS,
                payment.getId()
        );
        notificationRepository.save(notification);
    }

    @Transactional
    public void createPaymentStatusNotification(Payment payment) {
        if (payment.getStudent() == null) return;
        String amountStr = "$" + payment.getTotalPaid().setScale(2, RoundingMode.HALF_UP);
        String title;
        String message;

        switch (payment.getStatus()) {
            case CONFIRMED -> {
                title = "Payment Confirmed (" + amountStr + ")";
                String receiptPart = payment.getReceipt() != null
                        ? " Receipt: " + payment.getReceipt().getReceiptNumber() + "."
                        : "";
                message = "Your payment #" + payment.getId() + " of " + amountStr + " has been confirmed." + receiptPart;
            }
            case REJECTED -> {
                title = "Payment Rejected";
                message = "Your payment #" + payment.getId() + " of " + amountStr + " was rejected."
                        + (payment.getRemarks() != null ? " Reason: " + payment.getRemarks() : "");
            }
            case REFUNDED -> {
                title = "Payment Refunded (" + amountStr + ")";
                message = "Your payment #" + payment.getId() + " of " + amountStr + " has been refunded.";
            }
            default -> {
                return;
            }
        }

        Notification notification = new Notification(
                payment.getStudent(),
                title,
                message,
                NotificationCategory.PAYMENTS,
                payment.getId()
        );
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(User currentUser) {
        Student student = getStudentForUser(currentUser);
        return notificationRepository.findByStudentIdOrderByCreatedAtDesc(student.getId())
                .stream()
                .map(NotificationResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(User currentUser) {
        Student student = getStudentForUser(currentUser);
        return notificationRepository.countByStudentIdAndReadFalse(student.getId());
    }

    @Transactional
    public NotificationResponse markAsRead(User currentUser, Long notificationId) {
        Student student = getStudentForUser(currentUser);
        Notification notification = notificationRepository.findByIdAndStudentId(notificationId, student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllAsRead(User currentUser) {
        Student student = getStudentForUser(currentUser);
        return notificationRepository.markAllReadByStudentId(student.getId());
    }

    private Student getStudentForUser(User currentUser) {
        return studentRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for user: " + currentUser.getUsername()));
    }
}
