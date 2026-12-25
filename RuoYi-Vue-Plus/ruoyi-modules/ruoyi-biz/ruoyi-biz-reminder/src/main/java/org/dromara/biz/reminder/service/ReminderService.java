package org.dromara.biz.reminder.service;

import org.dromara.biz.reminder.entity.ReminderMessage;

import java.util.List;

public interface ReminderService {

    void checkAndGenerateReminders();

    List<ReminderMessage> getUserReminders(Long userId, Integer readStatus);

    void markAsRead(Long id);

    void sendReminder(ReminderMessage message);
}
