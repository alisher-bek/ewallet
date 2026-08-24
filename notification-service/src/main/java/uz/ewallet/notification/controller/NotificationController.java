package uz.ewallet.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
import uz.ewallet.notification.dto.NotificationResponse;
import uz.ewallet.notification.service.NotificationService;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Bildirishnomalar ro'yxati")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/my")
    @Operation(summary = "O'qilmagan/o'qilgan filtri bilan ro'yxat")
    public Page<NotificationResponse> myNotifications(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(required = false) Boolean read,
            @Parameter(hidden = true) @PageableDefault(size = 20) Pageable pageable) {
        return notificationService.getMyNotifications(userId, read, pageable);
    }
}
