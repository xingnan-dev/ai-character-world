package com.companion.agent;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.companion.common.exception.BusinessException;
import com.companion.common.result.ResultCode;
import com.companion.config.AgentProperties;
import com.companion.dto.request.AgentLinkedResourceRequest;
import com.companion.dto.request.AgentRunCreateRequest;
import com.companion.entity.AgentRun;
import com.companion.entity.enums.AgentRunStatus;
import com.companion.mapper.AgentRunMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

@Service
public class AgentRunCreationService {
    private final AgentRunMapper mapper;
    private final AgentProperties properties;
    private final AgentLinkedResourceResolver linkedResources;

    public AgentRunCreationService(AgentRunMapper mapper, AgentProperties properties,
                                   AgentLinkedResourceResolver linkedResources) {
        this.mapper = mapper;
        this.properties = properties;
        this.linkedResources = linkedResources;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AgentRun create(Long userId, AgentRunCreateRequest request) {
        if (userId == null || request == null || request.getRequestId() == null
                || request.getRequestId().isBlank() || request.getRequestId().trim().length() > 64
                || request.getGoal() == null || request.getGoal().isBlank()
                || request.getGoal().trim().length() > 4000) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "Invalid Agent run input");
        }
        String requestId = request.getRequestId().trim();
        String goal = request.getGoal().trim();
        int maxSteps = request.getMaxSteps() == null
                ? properties.getDefaultMaxSteps() : request.getMaxSteps();
        if (maxSteps < 1 || maxSteps > properties.getMaxStepsLimit()) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "maxSteps exceeds configured limit");
        }
        AgentLinkedResourceRequest requestedLink = request.getLinkedResource();
        String linkedType = requestedLink == null ? null : normalizedType(requestedLink.getType());
        Long linkedId = requestedLink == null ? null : requestedLink.getId();
        if (requestedLink != null && (linkedType == null || linkedId == null || linkedId <= 0)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                    "linkedResource must have type WORLD or CHARACTER and a positive id");
        }

        AgentRun existing = find(userId, requestId);
        if (existing != null) return same(existing, goal, maxSteps, linkedType, linkedId);

        // Ownership, type and availability are rechecked on the server for every new run.
        AgentLinkedResourceResolver.Resolved resolved = linkedResources.resolve(userId, requestedLink);

        LocalDateTime now = LocalDateTime.now();
        AgentRun run = new AgentRun();
        run.setUserId(userId);
        run.setRequestId(requestId);
        run.setGoal(goal);
        run.setStatus(AgentRunStatus.PENDING.name());
        run.setCurrentStep(0);
        run.setMaxSteps(maxSteps);
        if (resolved != null) {
            run.setLinkedResourceType(resolved.type());
            run.setLinkedResourceId(resolved.id());
            run.setLinkedResourceName(resolved.name());
        }
        run.setVersion(0);
        run.setExecutionVersion(0);
        run.setCreateTime(now);
        run.setUpdateTime(now);
        try {
            mapper.insert(run);
            return run;
        } catch (DuplicateKeyException exception) {
            return same(find(userId, requestId), goal, maxSteps, linkedType, linkedId);
        }
    }

    private AgentRun find(Long userId, String requestId) {
        return mapper.selectOne(new QueryWrapper<AgentRun>()
                .eq("user_id", userId).eq("request_id", requestId));
    }

    private AgentRun same(AgentRun run, String goal, int maxSteps, String linkedType, Long linkedId) {
        if (run == null) throw new IllegalStateException("Idempotent Agent Run missing");
        if (!goal.equals(run.getGoal()) || maxSteps != run.getMaxSteps()
                || !Objects.equals(linkedType, run.getLinkedResourceType())
                || !Objects.equals(linkedId, run.getLinkedResourceId())) {
            throw new BusinessException(409, "requestId already used with different Agent input");
        }
        return run;
    }

    private String normalizedType(String type) {
        if (type == null || type.isBlank()) return null;
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        return AgentLinkedResourceResolver.WORLD.equals(normalized)
                || AgentLinkedResourceResolver.CHARACTER.equals(normalized) ? normalized : null;
    }
}
