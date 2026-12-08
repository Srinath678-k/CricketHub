package com.crickethub.service;

import com.crickethub.entity.Notification;
import com.crickethub.repository.NotificationRepository;
import com.crickethub.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationPersistenceService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationPersistenceService(
        NotificationRepository notificationRepository,
        UserRepository userRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean isUserCommitted(Long userId) {
        return userId != null && userRepository.existsById(userId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Notification saveIdempotent(Notification notification) {
        return notificationRepository.saveAndFlush(notification);
    }
}
