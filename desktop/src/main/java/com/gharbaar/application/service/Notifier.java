package com.gharbaar.application.service;

import com.gharbaar.application.domain.User;

/**
 * =====================================================================
 * [LAYER: APPLICATION - SERVICE]  Notifier   «interface»   (DCD)
 *
 * [GRASP: Protected Variations]  controllers only know this interface.
 *     Today messages are saved in-app (InAppNotifier); tomorrow it could be
 *     EmailNotifier or SmsNotifier without changing any controller.
 * [OOP: Abstraction]  interface = pure abstraction ("implements").
 * [GoF: Strategy]     the notification channel is a swappable strategy.
 * =====================================================================
 */
public interface Notifier {

    // + notify(recipient, message): void
    void notify(User recipient, String message);

    // + notifyAdmins(message): void
    void notifyAdmins(String message);
}
