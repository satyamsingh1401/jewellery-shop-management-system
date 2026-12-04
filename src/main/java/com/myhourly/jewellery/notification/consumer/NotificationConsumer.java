
package com.myhourly.jewellery.notification.consumer;

import java.time.Instant;
import java.time.format.DateTimeParseException;

import com.myhourly.jewellery.product.service.ProductService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import com.myhourly.jewellery.notification.dto.LowStockEvent;
import com.myhourly.jewellery.notification.dto.OrderEvent;
import com.myhourly.jewellery.notification.service.NotificationService;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class NotificationConsumer {

	private final ObjectMapper objectMapper;
	private final NotificationService notificationService;
	private final ProductService productService;

	@Value("${notification.low-stock.recipient}")
	private String lowStockRecipient;

	// ================= ORDER EVENT CONSUMER =================

	@RetryableTopic(
			attempts = "3",
			backOff = @BackOff(delay = 1000, multiplier = 2.0),
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
	)
	@KafkaListener(
			topics = "${app.kafka.order-topic}",
			groupId = "${spring.kafka.consumer.group-id}"
	)
	public void consumeOrderEvent(@Payload String json) {

		OrderEvent event = objectMapper.readValue(json, OrderEvent.class);

		// 1. Validate event ID
		if (event.getEventId() == null || event.getEventId().isBlank()) {
			throw new IllegalArgumentException("Event ID is required");
		}

		// 2. Validate order ID and customer email
		if (event.getOrderId() == null ||
				event.getCustomerEmail() == null ||
				event.getCustomerEmail().isBlank()) {

			throw new IllegalArgumentException(
					"Order ID and customer email are required"
			);
		}

		// 3. Validate order status
		String status = event.getStatus();

		if (!"CREATED".equalsIgnoreCase(status) &&
				!"CONFIRMED".equalsIgnoreCase(status) &&
				!"CANCELLED".equalsIgnoreCase(status)) {

			throw new IllegalArgumentException(
					"Unsupported order status: " + status
			);
		}

		// 4. Create notification
		notificationService.createFromEvent(
				event.getEventId(),
				event.getCustomerEmail(),
				"ORDER_" + status.toUpperCase(),
				"Your jewellery order " + event.getOrderId()
						+ " is " + status.toLowerCase() + "."
		);
	}

	// ================= LOW STOCK VALIDATIONS =================

	private void validateOccurredAt(String occurredAt) {

		if (occurredAt == null || occurredAt.isBlank()) {
			throw new IllegalArgumentException(
					"Low-stock event occurred_at is required"
			);
		}

		try {
			Instant.parse(occurredAt);
		} catch (DateTimeParseException ex) {
			throw new IllegalArgumentException(
					"Invalid occurred_at timestamp. Expected ISO-8601 UTC format",
					ex
			);
		}
	}

	// Product ID must be greater than zero
	private void validateProductId(Long productId) {

		if (productId == null || productId <= 0) {
			throw new IllegalArgumentException(
					"Invalid product_id. Product ID must be greater than 0"
			);
		}
	}

	// ================= LOW STOCK EVENT CONSUMER =================

	@RetryableTopic(
			attempts = "3",
			backOff = @BackOff(delay = 1000, multiplier = 2.0),
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
	)
	@KafkaListener(
			topics = "${app.kafka.low-stock-topic}",
			groupId = "${spring.kafka.consumer.group-id}"
	)
	public void consumeLowStockEvent(@Payload String json) {

		LowStockEvent event =
				objectMapper.readValue(json, LowStockEvent.class);

		// 1. Validate event ID
		if (event.getEventId() == null || event.getEventId().isBlank()) {
			throw new IllegalArgumentException("Event ID is required");
		}

		// 2. Validate event type
		if (!"LowStockDetected".equals(event.getEventType())) {
			throw new IllegalArgumentException("Unsupported event type");
		}

		// 3. Validate event version
		if (event.getEventVersion() != 1) {
			throw new IllegalArgumentException("Unsupported event version");
		}

		// 4. Validate occurred_at timestamp
		validateOccurredAt(event.getOccurredAt());

		// 5. Validate product ID
		validateProductId(event.getProductId());

		// 6. Validate stock quantities
		if (event.getAvailableQuantity() < 0 ||
				event.getReorderLevel() < 0) {

			throw new IllegalArgumentException(
					"Invalid stock information. Quantities cannot be negative"
			);
		}

		// 7. Validate stock quantity against reorder level
		if (event.getAvailableQuantity() > event.getReorderLevel()) {
			throw new IllegalArgumentException(
					"Available quantity is above reorder level"
			);
		}

		// 8. Validate product existence using ProductService
		// This is an internal service call. No REST API or JWT is required.
		productService.getById(event.getProductId());

		System.out.println(
				"Product validation successful. Product ID: "
						+ event.getProductId()
		);

		// 9. Create notification only after all validations pass
		notificationService.createFromEvent(
				event.getEventId(),
				lowStockRecipient,
				"LOW_STOCK",
				"Low stock alert: Product ID " + event.getProductId()
						+ ". Available quantity: " + event.getAvailableQuantity()
						+ ", reorder level: " + event.getReorderLevel() + "."
		);
	}

	// ================= DEAD LETTER TOPIC HANDLER =================

	@DltHandler
	public void handleDlt(
			@Payload String message,
			@Header(KafkaHeaders.RECEIVED_TOPIC) String topic
	) {

		System.err.println("========== DEAD LETTER EVENT ==========");
		System.err.println("DLT Topic: " + topic);
		System.err.println("Failed Event: " + message);
		System.err.println("Event processing failed after configured attempts.");
		System.err.println("=======================================");
	}
}
