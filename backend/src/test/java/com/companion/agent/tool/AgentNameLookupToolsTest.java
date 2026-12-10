package com.companion.agent.tool;

import com.companion.agent.AgentExecutionException;
import com.companion.agent.AgentResourceLookupService;
import com.companion.agent.AgentLinkedResourceResolver;
import com.companion.agent.AgentResourceLookupService.LookupResult;
import com.companion.agent.AgentResourceLookupService.Status;
import com.companion.entity.AiCharacter;
import com.companion.entity.CharacterWorld;
import com.companion.mapper.CharacterMapper;
import com.companion.mapper.CharacterWorldMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("soft-delete-test")
class AgentNameLookupToolsTest {

    @Autowired AgentResourceLookupService lookup;
    @Autowired CharacterMapper characters;
    @Autowired CharacterWorldMapper worlds;
    @Autowired ObjectMapper json;

    FindWorldByNameTool worldTool;
    FindCharacterByNameTool characterTool;

    @BeforeEach
    void tools() {
        worldTool = new FindWorldByNameTool(lookup, json);
        characterTool = new FindCharacterByNameTool(lookup, json);
    }

    @Test
    void exactUniqueMatchIsScopedToTheCurrentOwner() {
        CharacterWorld world = world(74101L, "雨夜旧书店");
        world(74102L, "雨夜旧书店");

        LookupResult result = lookup.findWorlds(74101L, "雨夜旧书店");
        assertThat(result.status()).isEqualTo(Status.EXACT_MATCH);
        assertThat(result.candidates()).singleElement().satisfies(candidate -> {
            assertThat(candidate.id()).isEqualTo(world.getId());
            assertThat(candidate.type()).isEqualTo(AgentLinkedResourceResolver.WORLD);
            assertThat(candidate.name()).isEqualTo("雨夜旧书店");
        });

        LookupResult foreignOnly = lookup.findWorlds(74103L, "雨夜旧书店");
        assertThat(foreignOnly.status()).isEqualTo(Status.NOT_FOUND);
        assertThat(foreignOnly.candidates()).isEmpty();
    }

    @Test
    void duplicateExactNamesAreAmbiguousAndNeverSilentlyUnique() {
        world(74104L, "同名世界");
        world(74104L, "同名世界");
        LookupResult result = lookup.findWorlds(74104L, "同名世界");
        assertThat(result.status()).isEqualTo(Status.AMBIGUOUS);
        assertThat(result.candidates()).hasSize(2);
        assertThat(result.guidance()).contains("Do not guess");
    }

    @Test
    void partialMatchesAreReportedAsCandidatesOnly() {
        world(74105L, "旧书店");
        LookupResult result = lookup.findWorlds(74105L, "书");
        assertThat(result.status()).isEqualTo(Status.PARTIAL_MATCH);
        assertThat(result.candidates()).isNotEmpty();
        assertThat(result.guidance()).contains("never treat one as a unique match");
    }

    @Test
    void notFoundDoesNotClaimAbsoluteNonexistenceAndNoForeignLeak() {
        world(74106L, "星光车站");
        LookupResult missing = lookup.findWorlds(74107L, "星光车站");
        assertThat(missing.status()).isEqualTo(Status.NOT_FOUND);
        assertThat(missing.guidance()).contains("do not claim it absolutely does not exist");
    }

    @Test
    void likeWildcardsInNamesAreTreatedAsLiterals() {
        CharacterWorld literal = world(74108L, "100%_限定");
        world(74108L, "1000限定");
        world(74108L, "雨夜旧书店");

        LookupResult exact = lookup.findWorlds(74108L, "100%_限定");
        assertThat(exact.status()).isEqualTo(Status.EXACT_MATCH);
        assertThat(exact.candidates()).singleElement().satisfies(candidate ->
                assertThat(candidate.id()).isEqualTo(literal.getId()));

        LookupResult wildcardQuery = lookup.findWorlds(74108L, "%");
        assertThat(wildcardQuery.status()).isEqualTo(Status.PARTIAL_MATCH);
        assertThat(wildcardQuery.candidates()).extracting("id").containsOnly(literal.getId());
        LookupResult underscoreQuery = lookup.findWorlds(74108L, "_");
        assertThat(underscoreQuery.status()).isEqualTo(Status.PARTIAL_MATCH);
        assertThat(underscoreQuery.candidates()).extracting("id").containsOnly(literal.getId());
    }

    @Test
    void candidateListAndOutputAreBounded() {
        for (int index = 0; index < 7; index++) character(74109L, "重复角色");
        LookupResult result = lookup.findCharacters(74109L, "重复角色");
        assertThat(result.status()).isEqualTo(Status.AMBIGUOUS);
        assertThat(result.candidates()).hasSize(5);
        assertThat(result.hasMore()).isTrue();
    }

    @Test
    void inactiveAndDeletedResourcesAreNeverReturned() {
        AiCharacter inactive = character(74110L, "停用角色");
        characters.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<AiCharacter>()
                .eq("id", inactive.getId()).set("status", 0));
        LookupResult result = lookup.findCharacters(74110L, "停用角色");
        assertThat(result.status()).isEqualTo(Status.NOT_FOUND);
    }

    @Test
    void toolsSerializeStatusAndRejectInvalidArguments() throws Exception {
        world(74111L, "雾港");
        String output = worldTool.execute(74111L, json.readTree("{\"name\":\"雾港\"}"));
        assertThat(output).contains("\"status\":\"EXACT_MATCH\"").contains("\"id\":" + idOf(74111L));

        assertThatThrownBy(() -> worldTool.validate(json.readTree("{\"name\":\"雾港\",\"userId\":1}")))
                .isInstanceOf(AgentExecutionException.class);
        assertThatThrownBy(() -> worldTool.validate(json.readTree("{\"name\":\"\"}")))
                .isInstanceOf(AgentExecutionException.class);
        assertThatThrownBy(() -> worldTool.validate(json.readTree("{\"name\":\"" + "x".repeat(101) + "\"}")))
                .isInstanceOf(AgentExecutionException.class);
        assertThatThrownBy(() -> characterTool.validate(json.readTree("{\"name\":\"" + "x".repeat(81) + "\"}")))
                .isInstanceOf(AgentExecutionException.class);
    }

    private long idOf(Long userId) {
        return worlds.selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<CharacterWorld>()
                        .eq("owner_user_id", userId))
                .get(0).getId();
    }

    private CharacterWorld world(Long userId, String name) {
        CharacterWorld world = new CharacterWorld();
        world.setOwnerUserId(userId);
        world.setName(name);
        world.setStatus(1);
        world.setCreateTime(LocalDateTime.now());
        world.setUpdateTime(LocalDateTime.now());
        worlds.insert(world);
        return world;
    }

    private AiCharacter character(Long userId, String name) {
        AiCharacter character = new AiCharacter();
        character.setUserId(userId);
        character.setCharacterType(1);
        character.setName(name);
        character.setGenerateType(0);
        character.setVisualType(0);
        character.setStatus(1);
        character.setCreateTime(LocalDateTime.now());
        character.setUpdateTime(LocalDateTime.now());
        characters.insert(character);
        return character;
    }
}
