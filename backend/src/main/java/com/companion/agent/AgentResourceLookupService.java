package com.companion.agent;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.companion.entity.AiCharacter;
import com.companion.entity.CharacterWorld;
import com.companion.mapper.CharacterMapper;
import com.companion.mapper.CharacterWorldMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Bounded, ownership-scoped name lookup used by read-only Agent tools. Partial matching is
 * always reported as ambiguous; a partial hit is never returned as a unique match.
 */
@Service
public class AgentResourceLookupService {

    private static final int MAX_CANDIDATES = 5;
    private static final int MAX_RESULTS = MAX_CANDIDATES + 1;

    private final CharacterWorldMapper worlds;
    private final CharacterMapper characters;

    public AgentResourceLookupService(CharacterWorldMapper worlds, CharacterMapper characters) {
        this.worlds = worlds;
        this.characters = characters;
    }

    public LookupResult findWorlds(Long userId, String rawName) {
        String name = normalize(rawName);
        List<CharacterWorld> exact = worlds.selectList(new QueryWrapper<CharacterWorld>()
                .eq("owner_user_id", userId).eq("status", 1).eq("name", name)
                .orderByDesc("update_time").orderByDesc("id")
                .last("LIMIT " + MAX_RESULTS));
        if (!exact.isEmpty()) {
            List<Candidate> candidates = exact.stream().limit(MAX_CANDIDATES)
                    .map(world -> new Candidate(world.getId(), world.getName(),
                            AgentLinkedResourceResolver.WORLD, world.getScene())).toList();
            boolean hasMore = exact.size() > MAX_CANDIDATES;
            return exact.size() == 1
                    ? new LookupResult(name, Status.EXACT_MATCH, candidates, hasMore, GUIDANCE_EXACT)
                    : new LookupResult(name, Status.AMBIGUOUS, candidates, hasMore, GUIDANCE_AMBIGUOUS);
        }
        List<CharacterWorld> partial = worlds.selectList(worldPartialQuery(userId, name)
                .orderByDesc("update_time").orderByDesc("id")
                .last("LIMIT " + MAX_RESULTS));
        if (!partial.isEmpty()) {
            List<Candidate> candidates = partial.stream().limit(MAX_CANDIDATES)
                    .map(world -> new Candidate(world.getId(), world.getName(),
                            AgentLinkedResourceResolver.WORLD, world.getScene())).toList();
            return new LookupResult(name, Status.PARTIAL_MATCH, candidates,
                    partial.size() > MAX_CANDIDATES, GUIDANCE_PARTIAL);
        }
        return new LookupResult(name, Status.NOT_FOUND, List.of(), false, GUIDANCE_NOT_FOUND);
    }

    public LookupResult findCharacters(Long userId, String rawName) {
        String name = normalize(rawName);
        List<AiCharacter> exact = characters.selectList(new QueryWrapper<AiCharacter>()
                .eq("user_id", userId).eq("status", 1).eq("name", name)
                .orderByDesc("update_time").orderByDesc("id")
                .last("LIMIT " + MAX_RESULTS));
        if (!exact.isEmpty()) {
            List<Candidate> candidates = exact.stream().limit(MAX_CANDIDATES)
                    .map(character -> new Candidate(character.getId(), character.getName(),
                            AgentLinkedResourceResolver.CHARACTER, character.getIdentity())).toList();
            boolean hasMore = exact.size() > MAX_CANDIDATES;
            return exact.size() == 1
                    ? new LookupResult(name, Status.EXACT_MATCH, candidates, hasMore, GUIDANCE_EXACT)
                    : new LookupResult(name, Status.AMBIGUOUS, candidates, hasMore, GUIDANCE_AMBIGUOUS);
        }
        List<AiCharacter> partial = characters.selectList(characterPartialQuery(userId, name)
                .orderByDesc("update_time").orderByDesc("id")
                .last("LIMIT " + MAX_RESULTS));
        if (!partial.isEmpty()) {
            List<Candidate> candidates = partial.stream().limit(MAX_CANDIDATES)
                    .map(character -> new Candidate(character.getId(), character.getName(),
                            AgentLinkedResourceResolver.CHARACTER, character.getIdentity())).toList();
            return new LookupResult(name, Status.PARTIAL_MATCH, candidates,
                    partial.size() > MAX_CANDIDATES, GUIDANCE_PARTIAL);
        }
        return new LookupResult(name, Status.NOT_FOUND, List.of(), false, GUIDANCE_NOT_FOUND);
    }

    private QueryWrapper<CharacterWorld> worldPartialQuery(Long userId, String name) {
        return new QueryWrapper<CharacterWorld>()
                .eq("owner_user_id", userId).eq("status", 1)
                .apply("name LIKE {0} ESCAPE '!'", "%" + escapeLike(name) + "%");
    }

    private QueryWrapper<AiCharacter> characterPartialQuery(Long userId, String name) {
        return new QueryWrapper<AiCharacter>()
                .eq("user_id", userId).eq("status", 1)
                .apply("name LIKE {0} ESCAPE '!'", "%" + escapeLike(name) + "%");
    }

    private String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private String normalize(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty()) throw new AgentExecutionException("INVALID_TOOL_ARGUMENTS",
                "Invalid tool arguments", false);
        return name;
    }

    private static final String GUIDANCE_EXACT =
            "Exactly one owned resource has this name. Use its id with the matching get_*_context tool.";
    private static final String GUIDANCE_AMBIGUOUS =
            "More than one owned resource has this exact name. Do not guess; return FINAL asking the user which one to use.";
    private static final String GUIDANCE_PARTIAL =
            "No exact name matched. These are partial candidates only; never treat one as a unique match. Ask the user to choose or provide the full name.";
    private static final String GUIDANCE_NOT_FOUND =
            "No owned resource matched this name. The name may differ or the resource may not exist under the current account; do not claim it absolutely does not exist. Ask the user to verify the name or select it explicitly.";

    public enum Status { EXACT_MATCH, AMBIGUOUS, PARTIAL_MATCH, NOT_FOUND }

    public record Candidate(Long id, String name, String type, String descriptor) {}

    public record LookupResult(String query, Status status, List<Candidate> candidates,
                               boolean hasMore, String guidance) {}
}
