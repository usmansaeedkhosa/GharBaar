package com.gharbaar.persistence;

import com.gharbaar.application.domain.Notification;

import java.util.List;

/**
 * =====================================================================
 * [LAYER: PERSISTENCE]  NotificationRepository   «pure fabrication»
 * Table: notifications  (used by InAppNotifier)
 * =====================================================================
 */
public class NotificationRepository {

    private final PersistenceHandler db;            // [UML: Aggregation]

    public NotificationRepository(PersistenceHandler db) { this.db = db; }

    public void save(int recipientId, String message) {
        db.insert("INSERT INTO notifications (recipient_id, message) VALUES (?,?)", recipientId, message);
    }

    /** One copy of the message for every admin (rows of the admins table). */
    public void saveForAdmins(String message) {
        db.execute("INSERT INTO notifications (recipient_id, message) SELECT user_id, ? FROM admins", message);
    }

    public List<Notification> findByRecipient(int userId) {
        return db.query("SELECT * FROM notifications WHERE recipient_id=? ORDER BY created_at DESC, notification_id DESC LIMIT 50",
                rs -> new Notification(rs.getInt("notification_id"), rs.getString("message"),
                        rs.getBoolean("is_read"), PersistenceHandler.dateTime(rs, "created_at")), userId);
    }

    public void markAllRead(int userId) {
        db.execute("UPDATE notifications SET is_read=TRUE WHERE recipient_id=?", userId);
    }
}
