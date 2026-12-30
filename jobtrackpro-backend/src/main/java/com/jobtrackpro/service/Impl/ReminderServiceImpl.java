package com.jobtrackpro.service.Impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.jobtrackpro.exception.ForbiddenException;
import com.jobtrackpro.exception.ResourceNotFoundException;
import com.jobtrackpro.exception.UnauthorizedException;
import com.jobtrackpro.model.Reminder;
import com.jobtrackpro.model.User;
import com.jobtrackpro.repository.ReminderRepository;
import com.jobtrackpro.repository.UserRepository;
import com.jobtrackpro.service.ReminderService;

@Service
public class ReminderServiceImpl implements ReminderService{

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReminderRepository reminderRepository;

    
    public Reminder createReminder(Long userId, Reminder reminder) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UnauthorizedException("User not found"));
        // Ignore any id sent by the client: save() with an existing id would overwrite that row
        reminder.setReminderId(null);
        reminder.setUser(user);
        return reminderRepository.save(reminder);

    }

    
    public List<Reminder> getReminderByUser(Long userId) {
        return reminderRepository.findByUser_Id(userId);
    }


    public void deleteReminder(Long reminderId, Long userId) {
        Reminder reminder = reminderRepository.findById(reminderId)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found"));
        if (reminder.getUser() == null || !reminder.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this reminder");
        }
        reminderRepository.delete(reminder);
    }
    
}
