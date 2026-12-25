package org.dromara.biz.reminder.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.biz.reminder.entity.ReminderMessage;
import org.dromara.biz.reminder.mapper.ReminderMessageMapper;
import org.dromara.biz.reminder.service.ReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderServiceImpl implements ReminderService {

    private final ReminderMessageMapper messageMapper;

    @Override
    public void checkAndGenerateReminders() {
        log.info("[Reminder] check reminders at {}", LocalDateTime.now());
    }

    @Override
    public List<ReminderMessage> getUserReminders(Long userId, Integer readStatus) {
        LambdaQueryWrapper<ReminderMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ReminderMessage::getTargetUserId, userId);
        if (readStatus != null) wrapper.eq(ReminderMessage::getReadStatus, readStatus);
        wrapper.orderByDesc(ReminderMessage::getCreatedAt).last("limit 100");
        return messageMapper.selectList(wrapper);
    }

    @Override
    public void markAsRead(Long id) {
        ReminderMessage msg = messageMapper.selectById(id);
        if (msg != null && msg.getReadStatus() != 1) {
            msg.setReadStatus(1);
            messageMapper.updateById(msg);
        }
    }

    @Override
    public void sendReminder(ReminderMessage message) {
        message.setSentTime(LocalDateTime.now());
        message.setSendStatus(1);
        if (message.getId() != null) {
            messageMapper.updateById(message);
        } else {
            messageMapper.insert(message);
        }
    }
}
