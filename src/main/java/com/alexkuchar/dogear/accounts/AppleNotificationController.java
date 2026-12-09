package com.alexkuchar.dogear.accounts;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AuthController.BASE_PATH)
class AppleNotificationController {

    static final String NOTIFICATIONS_PATH = "/apple/notifications";

    private final AppleNotifications notifications;

    AppleNotificationController(AppleNotifications notifications) {
        this.notifications = notifications;
    }

    @PostMapping(NOTIFICATIONS_PATH)
    void receive(@Valid @RequestBody NotificationRequest request) {
        notifications.apply(notifications.verify(request.payload()));
    }

    record NotificationRequest(@NotBlank String payload) {
    }
}
