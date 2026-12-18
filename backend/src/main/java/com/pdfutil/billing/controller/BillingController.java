package com.pdfutil.billing.controller;

import com.pdfutil.billing.entity.Plan;
import com.pdfutil.billing.entity.Subscription;
import com.pdfutil.billing.repository.PlanRepository;
import com.pdfutil.billing.repository.SubscriptionRepository;
import com.pdfutil.billing.service.PlanLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BillingController {

    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PlanLimitService planLimitService;

    @GetMapping("/billing/plans")
    public ResponseEntity<List<Plan>> getPlans() {
        return ResponseEntity.ok(planRepository.findAll());
    }

    @GetMapping("/billing/subscription")
    public ResponseEntity<Map<String, Object>> getSubscription(@AuthenticationPrincipal UUID userId) {
        String planName = planLimitService.getUserPlan(userId);
        Plan plan = planLimitService.getPlan(userId);

        return subscriptionRepository.findByUserId(userId)
            .map(sub -> ResponseEntity.ok(Map.<String, Object>of(
                "plan", planName,
                "status", sub.getStatus(),
                "currentPeriodEnd", sub.getCurrentPeriodEnd() != null
                    ? sub.getCurrentPeriodEnd().toString() : null
            )))
            .orElseGet(() -> ResponseEntity.ok(Map.<String, Object>of(
                "plan", "FREE",
                "status", "ACTIVE",
                "limits", Map.of(
                    "maxFileSizeMb", plan.getMaxFileSizeBytes() / 1048576,
                    "maxJobsPerDay", plan.getMaxJobsPerDay(),
                    "ocrEnabled", plan.isOcrEnabled()
                )
            )));
    }
}
