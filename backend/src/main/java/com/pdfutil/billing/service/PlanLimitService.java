package com.pdfutil.billing.service;

import com.pdfutil.billing.entity.Plan;
import com.pdfutil.billing.entity.Subscription;
import com.pdfutil.billing.repository.PlanRepository;
import com.pdfutil.billing.repository.SubscriptionRepository;
import com.pdfutil.common.exception.ApiException;
import com.pdfutil.job.repository.ProcessingJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlanLimitService {

    private final SubscriptionRepository subscriptionRepository;
    private final PlanRepository planRepository;
    private final ProcessingJobRepository jobRepository;

    public String getUserPlan(UUID userId) {
        return subscriptionRepository.findByUserId(userId)
            .map(Subscription::getPlan)
            .orElse("FREE");
    }

    public Plan getPlan(UUID userId) {
        String planName = getUserPlan(userId);
        return planRepository.findByName(planName)
            .orElseGet(() -> planRepository.findByName("FREE")
                .orElseThrow(() -> new IllegalStateException("FREE plan not found")));
    }

    public void validateFileSizeLimit(UUID userId, long sizeBytes) {
        Plan plan = getPlan(userId);
        if (sizeBytes > plan.getMaxFileSizeBytes()) {
            throw ApiException.tooManyRequests("FILE_TOO_LARGE",
                String.format("File size %.1fMB exceeds your plan limit of %.1fMB",
                    sizeBytes / 1048576.0, plan.getMaxFileSizeBytes() / 1048576.0));
        }
    }

    public void validateDailyJobLimit(UUID userId) {
        Plan plan = getPlan(userId);
        Instant since = Instant.now().minus(1, ChronoUnit.DAYS);
        long count = jobRepository.countByUserIdAndCreatedAtAfter(userId, since);
        if (count >= plan.getMaxJobsPerDay()) {
            throw ApiException.tooManyRequests("PLAN_LIMIT_EXCEEDED",
                String.format("Daily job limit of %d reached for your plan", plan.getMaxJobsPerDay()));
        }
    }

    public void validateOperationAccess(UUID userId, String operation) {
        Plan plan = getPlan(userId);
        if ("OCR".equals(operation) && !plan.isOcrEnabled()) {
            throw ApiException.forbidden("OCR is not available on your current plan. Please upgrade to Pro or Business.");
        }
    }

    public void validateFilesPerJobLimit(UUID userId, int fileCount) {
        Plan plan = getPlan(userId);
        if (fileCount > plan.getMaxFilesPerJob()) {
            throw ApiException.badRequest("TOO_MANY_FILES",
                String.format("You can process at most %d files per job on your plan", plan.getMaxFilesPerJob()));
        }
    }
}
