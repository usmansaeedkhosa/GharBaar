package com.gharbaar.application.service;

import com.gharbaar.application.domain.User;
import com.gharbaar.persistence.NotificationRepository;

/**
 * =====================================================================
 * [LAYER: APPLICATION - SERVICE]  InAppNotifier  implements Notifier   (DCD)
 * [OOP: Polymorphism / "implements"]  concrete implementation of the
 *     Notifier interface; saves messages in the notifications table so the
 *     user sees them under "Notifications".
 * =====================================================================
 */
public class InAppNotifier implements Notifier {

    private final NotificationRepository repo;      // [UML: Aggregation] given from outside

    public InAppNotifier(NotificationRepository repo) { this.repo = repo; }

    @Override
    public void notify(User recipient, String message) {
        repo.save(recipient.getUserID(), message);
    }

    @Override
    public void notifyAdmins(String message) {
        repo.saveForAdmins(message);
    }
}
