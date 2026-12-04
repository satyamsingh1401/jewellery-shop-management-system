package com.myhourly.jewellery.notification.service;


import java.util.List;

import com.myhourly.jewellery.common.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.myhourly.jewellery.notification.dto.NotificationRequest;
import com.myhourly.jewellery.notification.entity.Notification;
import com.myhourly.jewellery.notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {
	private final NotificationRepository notificationRepository;
	

@Transactional(propagation = Propagation.NOT_SUPPORTED)
public boolean createFromEvent(
        String eventId,
        String recipient,
        String type,
        String message) {

    if (eventId == null || eventId.isBlank()) {
        throw new IllegalArgumentException("Event ID is required");
    }

    // 1. Check whether the event was already processed
    if (notificationRepository.existsByEventId(eventId)) {
        System.out.println("Duplicate event skipped: " + eventId);
        return false;
    }

    // 2. Prepare the notification
    Notification notification = new Notification();

    notification.setEventId(eventId);
    notification.setRecipient(recipient);
    notification.setType(type);
    notification.setMessage(message);
    notification.setStatus("CREATED");
    notification.setAttemptCount(0);


	try {

		// Save notification only once
		Notification saved = notificationRepository.saveAndFlush(notification);

		// Debugging logs
		System.out.println("========== SAVED NOTIFICATION ==========");
		System.out.println("ID: " + saved.getId());
		System.out.println("Event ID: " + saved.getEventId());
		System.out.println("Recipient: " + saved.getRecipient());
		System.out.println("Type: " + saved.getType());
		System.out.println("Message: " + saved.getMessage());
		System.out.println("Status: " + saved.getStatus());
		System.out.println("Attempt Count: " + saved.getAttemptCount());
		System.out.println("Created At: " + saved.getCreatedAt());
		System.out.println("========================================");

		System.out.println("Notification created for event: " + eventId);

		return true;

	} catch (DataIntegrityViolationException exception) {

		if (notificationRepository.existsByEventId(eventId)) {

			System.out.println(
					"Concurrent duplicate event skipped: " + eventId
			);

			return false;
		}

		throw exception;
	}

}

	
	@Transactional
	public Notification create( String recipient, String type, String message ) {
		
		Notification notification = new Notification();
		
		notification.setRecipient(recipient);
		notification.setType(type);
		notification.setMessage(message);
		notification.setStatus("CREATED");
		
		 Notification save = notificationRepository.save(notification);
		 System.out.println("Notification Saved!!"+ save.getMessage());
		 
		 return save;
		
	}
	
	public Notification createManual(NotificationRequest request) {
		return create(request.getRecipient(),
				request.getType(),
				request.getMessage());
	}
	
	public List<Notification> getAll(){
		return notificationRepository.findAllByOrderByCreatedAtDesc();
	}
	
	public Notification getById(Long id) {
		return notificationRepository.findById(id).orElseThrow(()-> 
		new ResourceNotFoundException("Notification not found: "+id));
	}
	
	public List<Notification> getByRecipient(String recipient){
		return notificationRepository.findByRecipientOrderByCreatedAtDesc(recipient);
	}
	
	public List<Notification> getByType(String type){
		return notificationRepository.findByTypeOrderByCreatedAtDesc(type);
	}

}
