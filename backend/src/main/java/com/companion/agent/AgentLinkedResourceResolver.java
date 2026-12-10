package com.companion.agent;

import com.companion.common.exception.BusinessException;
import com.companion.common.result.ResultCode;
import com.companion.dto.request.AgentLinkedResourceRequest;
import com.companion.dto.response.CharacterResponse;
import com.companion.dto.response.WorldResponse;
import com.companion.entity.AgentRun;
import com.companion.service.CharacterService;
import com.companion.service.CharacterWorldService;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Resolves the optional structured resource selected by the user. Only the server-side
 * identity returned by the ownership-checked query services is trusted; names supplied by
 * the client are never accepted.
 */
@Component
public class AgentLinkedResourceResolver {

    public static final String WORLD = "WORLD";
    public static final String CHARACTER = "CHARACTER";

    private final CharacterWorldService worlds;
    private final CharacterService characters;

    public AgentLinkedResourceResolver(CharacterWorldService worlds, CharacterService characters) {
        this.worlds = worlds;
        this.characters = characters;
    }

    public Resolved resolve(Long userId, AgentLinkedResourceRequest request) {
        if (request == null) return null;
        String type = normalizedType(request.getType());
        Long id = request.getId();
        if (type == null) throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                "linkedResource.type must be WORLD or CHARACTER");
        if (id == null || id <= 0) throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                "linkedResource.id must be a positive integer");
        String name = switch (type) {
            case WORLD -> {
                WorldResponse world = worlds.get(userId, id);
                yield world.getName();
            }
            case CHARACTER -> {
                CharacterResponse character = characters.get(userId, id);
                yield character.getName();
            }
            default -> throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                    "linkedResource.type must be WORLD or CHARACTER");
        };
        return new Resolved(type, id, name == null ? "" : name);
    }

    /**
     * Revalidates the persisted association immediately before execution. A deleted,
     * foreign or otherwise unavailable resource fails the run with actionable guidance.
     */
    public void revalidate(Long userId, AgentRun run) {
        if (run == null || run.getLinkedResourceType() == null) return;
        String type = normalizedType(run.getLinkedResourceType());
        if (type == null || run.getLinkedResourceId() == null) {
            throw new AgentExecutionException("LINKED_RESOURCE_UNAVAILABLE",
                    "关联对象记录无效。请重新选择对象后新建任务。", false);
        }
        try {
            switch (type) {
                case WORLD -> worlds.get(userId, run.getLinkedResourceId());
                case CHARACTER -> characters.get(userId, run.getLinkedResourceId());
                default -> throw new AgentExecutionException("LINKED_RESOURCE_UNAVAILABLE",
                        "关联对象记录无效。请重新选择对象后新建任务。", false);
            }
        } catch (BusinessException unavailable) {
            throw new AgentExecutionException("LINKED_RESOURCE_UNAVAILABLE",
                    "关联的" + (WORLD.equals(type) ? "世界" : "角色")
                            + "已不可用（可能已删除或无权访问）。请在目标中写明名称，或重新选择对象后新建任务。",
                    false, -1, unavailable);
        }
    }

    private String normalizedType(String type) {
        if (type == null || type.isBlank()) return null;
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        return WORLD.equals(normalized) || CHARACTER.equals(normalized) ? normalized : null;
    }

    public record Resolved(String type, Long id, String name) {}
}
