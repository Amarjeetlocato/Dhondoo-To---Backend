package com.whoami.launch.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.locato.constants.events.service.ServiceCreatedEvent;
import com.locato.constants.events.service.ServiceDeletedEvent;
import com.locato.constants.events.service.ServiceUpdatedEvent;
import com.locato.constants.topics.KafkaTopics;
import com.whoami.launch.service.NotificationService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ServiceEventConsumer {

	private final NotificationService notificationService;

	@KafkaListener(topics = "${KAFKA_TOPIC_SERVICE_EVENTS:service-events}", groupId = "notification-group")
	public void consume(Object event) {

		if (event instanceof ServiceCreatedEvent e) {
			notificationService.handleServiceCreated(e);
		}

		else if (event instanceof ServiceUpdatedEvent e) {
			notificationService.handleServiceUpdated(e);
		}

		else if (event instanceof ServiceDeletedEvent e) {
			notificationService.handleServiceDeleted(e);
		}

		else if (event instanceof java.util.Map<?, ?> map) {
			String eventType = map.get("eventType") != null ? map.get("eventType").toString() : null;
			String userId = map.get("userId") != null ? map.get("userId").toString() : null;
			String serviceId = map.get("serviceId") != null ? map.get("serviceId").toString() : null;
			String serviceName = map.get("serviceName") != null ? map.get("serviceName").toString() : "Service";

			if (userId != null && serviceId != null) {
				if ("SERVICE_DELETED".equals(eventType)) {
					notificationService.createNotification(
							com.whoami.launch.dto.NotificationRequest.builder()
									.userId(userId)
									.title("Service Deleted 🗑️")
									.message("Service '" + serviceName + "' was deleted.")
									.targetId(serviceId)
									.targetType("SERVICE")
									.type(com.whoami.launch.enums.NotificationType.SERVICE)
									.sendPush(true)
									.deepLink("/account")
									.build()
					);
				} else if ("SERVICE_UPDATED".equals(eventType)) {
					notificationService.createNotification(
							com.whoami.launch.dto.NotificationRequest.builder()
									.userId(userId)
									.title("Service Updated ✏️")
									.message("Service '" + serviceName + "' was updated successfully.")
									.targetId(serviceId)
									.targetType("SERVICE")
									.type(com.whoami.launch.enums.NotificationType.SERVICE)
									.sendPush(true)
									.deepLink("/service/" + serviceId)
									.build()
					);
				} else {
					notificationService.createNotification(
							com.whoami.launch.dto.NotificationRequest.builder()
									.userId(userId)
									.title("Service Created 🛠️")
									.message("Your service '" + serviceName + "' has been created successfully.")
									.targetId(serviceId)
									.targetType("SERVICE")
									.type(com.whoami.launch.enums.NotificationType.SERVICE)
									.sendPush(true)
									.deepLink("/service/" + serviceId)
									.build()
					);
				}
			}
		}
	}
}
