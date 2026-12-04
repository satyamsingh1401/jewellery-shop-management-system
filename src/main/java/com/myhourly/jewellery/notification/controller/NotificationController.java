package com.myhourly.jewellery.notification.controller;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.myhourly.jewellery.notification.dto.LowStockEvent;
import com.myhourly.jewellery.notification.dto.NotificationRequest;
import com.myhourly.jewellery.notification.dto.OrderEvent;
import com.myhourly.jewellery.notification.entity.Notification;
import com.myhourly.jewellery.notification.service.NotificationProducer;
import com.myhourly.jewellery.notification.service.NotificationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("api/notifications")
@RequiredArgsConstructor
@Validated
public class NotificationController {
	
	private final NotificationService notificationService;
	private final NotificationProducer notificationProducer;
	
	@PostMapping
	@ResponseStatus(code = HttpStatus.CREATED)
	public Notification create(@Valid @RequestBody NotificationRequest notification) {
		return notificationService.createManual(notification);
	}
	
	@GetMapping
	public List<Notification> getAll(){
		return notificationService.getAll();
	}

	@GetMapping("/{id}")
	public Notification getById(@PathVariable Long id) {
		return  notificationService.getById(id);
	}
	
	@GetMapping("/recipient")
	public List<Notification> getByRecipient(@RequestParam
											 @NotBlank(message = "Email is required")
											 @Email(message = "Please provide a valid email address") String email){
		return notificationService.getByRecipient(email);
	}
	
	@GetMapping("/type")
	public List<Notification> getByType(@RequestParam
											@NotBlank(message = "Notification type is required") String type){
		return notificationService.getByType(type);
	}
	
	// Test endpoint: publishes an event to Kafka.

	@PostMapping("/test/order-event")
	@ResponseStatus(code = HttpStatus.ACCEPTED)
	public String publishOrderEvent(@RequestBody OrderEvent event) {
	    notificationProducer.publishOrderEvent(event);
	    return "Order event submitted to Kafka";
	}

	@PostMapping("/test/low-stock-event")
	@ResponseStatus(code = HttpStatus.ACCEPTED)
	public String publishLowStockEvent(@RequestBody LowStockEvent event) {
	    notificationProducer.publishLowStockEvent(event);
	    return "Low-stock event submitted to Kafka";
	}
}
