package com.ledgerflow.dlqmonitor;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DlqStatusController {

    private final DlqMonitorService dlqMonitorService;

    public DlqStatusController(DlqMonitorService dlqMonitorService) {
        this.dlqMonitorService = dlqMonitorService;
    }

    @GetMapping("/health/dlq-status")
    public Map<String, Object> dlqStatus() {
        List<DlqDepth> depths = dlqMonitorService.currentDepths();
        long totalMessages = depths.stream()
                .map(DlqDepth::depth)
                .filter(java.util.Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();

        return Map.of(
                "queues", depths,
                "totalMessages", totalMessages,
                "healthy", totalMessages == 0
        );
    }
}
