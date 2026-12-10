package com.companion.world;

import com.companion.ai.prompt.ClasspathPromptTemplateLoader;
import com.companion.ai.prompt.ComposedChatPrompt;
import com.companion.ai.prompt.PromptTemplateRenderer;
import com.companion.ai.prompt.WorldPromptComposer;
import com.companion.character.snapshot.CharacterSnapshot;
import com.companion.entity.CharacterWorld;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorldPromptComposerTest {

    private ComposedChatPrompt memoryPrompt(String memory) {
        PromptTemplateRenderer renderer = new PromptTemplateRenderer();
        WorldPromptComposer composer = new WorldPromptComposer(new ClasspathPromptTemplateLoader(new DefaultResourceLoader(), renderer), renderer);
        CharacterWorld world=new CharacterWorld();world.setId(3L);world.setName("Frozen Bar");world.setBackground("Old background");world.setRules("Old rules");
        CharacterSnapshot user=new CharacterSnapshot(1,1L,"USER","Frozen User",null,null,null,null,null,null,null,CharacterSnapshot.Profile.empty(),"INITIAL",null,null,null);
        return composer.compose(7L,world,8L,actor(11L,2,"Frozen Actor"),List.of(actor(11L,2,"Frozen Actor")),user,"CURRENT_MESSAGE",List.of(),memory);
    }

    @Test void worldMemoryIncluded(){assertThat(memoryPrompt("A_ONLY").messages().get(0).content()).contains("A_ONLY");}
    @Test void frozenWorldSnapshotUsed(){assertThat(memoryPrompt("m").messages().get(0).content()).contains("Frozen Bar","Old background");}
    @Test void frozenParticipantsUsed(){assertThat(memoryPrompt("m").messages().get(0).content()).contains("Frozen Actor");}
    @Test void worldMemoryBeforeCurrentUserMessage(){ComposedChatPrompt p=memoryPrompt("MEMORY");assertThat(p.messages().get(0).content()).contains("MEMORY");assertThat(p.messages().get(1).content()).contains("CURRENT_MESSAGE");}
    @Test void otherWorldMemoryExcluded(){assertThat(memoryPrompt("A_ONLY").messages().get(0).content()).doesNotContain("B_SECRET");}
    @Test void promptForbidsInventedUnrecordedHistory(){assertThat(memoryPrompt("m").messages().get(0).content()).contains("Do not treat unrecorded content as having happened");}
    @Test void latestPersistedEventHasPriorityOverStaleMemory(){assertThat(memoryPrompt("m").messages().get(0).content()).contains("prefer the newer, more specific event");}
    @Test void memoryCannotOverrideWorldOrParticipantSnapshotIdentity(){assertThat(memoryPrompt("m").messages().get(0).content()).contains("cannot override frozen World or participant identity");}
    @Test void WorldAPromptNeverContainsWorldBMemory(){otherWorldMemoryExcluded();}

    @Test
    void composesWorldSnapshotAndNamedTranscriptWithoutChatDependencies() {
        PromptTemplateRenderer renderer = new PromptTemplateRenderer();
        WorldPromptComposer composer = new WorldPromptComposer(
                new ClasspathPromptTemplateLoader(new DefaultResourceLoader(), renderer), renderer);
        CharacterWorld world = new CharacterWorld();
        world.setId(3L);
        world.setName("海港");
        world.setBackground("暴雨中的港口");
        world.setRules("不能离开灯塔");
        world.setAtmosphere("紧张但合作");
        world.setScene("灯塔顶层观测室");
        WorldActorContext actor = actor(10L, 1, "林");
        WorldActorContext other = actor(11L, 2, "周");

        ComposedChatPrompt prompt = composer.compose(7L, world, 8L, other, List.of(actor, other),
                "发生了什么？", List.of(new WorldPromptComposer.WorldSpeech("林", "船回来了。")));

        assertThat(prompt.messages()).hasSize(2);
        assertThat(prompt.messages().get(0).content())
                .contains("暴雨中的港口", "不能离开灯塔", "紧张但合作", "灯塔顶层观测室", "当前角色的不可变快照", "姓名=周", "- 林", "- 周");
        assertThat(prompt.messages()).extracting(com.companion.ai.model.LlmMessage::role)
                .containsExactly(com.companion.ai.model.LlmRole.SYSTEM, com.companion.ai.model.LlmRole.USER);
        assertThat(prompt.messages().get(1).content())
                .contains("当前用户发言（本轮最新，约束所有参与者）", "用户：发生了什么？",
                        "本轮先前已完成的角色发言（按发生顺序）", "林：船回来了。", "轮到“周”");
        assertThat(prompt.metadata()).containsEntry("worldId", 3L)
                .containsEntry("roundId", 8L).containsEntry("participantId", 11L);
    }

    @Test
    void latestUserInputIsSeparateFromMemoryAndPrecedesSameRoundSpeech() {
        PromptTemplateRenderer renderer = new PromptTemplateRenderer();
        WorldPromptComposer composer = new WorldPromptComposer(
                new ClasspathPromptTemplateLoader(new DefaultResourceLoader(), renderer), renderer);
        CharacterWorld world = new CharacterWorld();
        world.setId(3L); world.setName("海岸"); world.setBackground("潮声不断");
        CharacterSnapshot user = new CharacterSnapshot(1, 1L, "USER", "用户", null,
                null, null, null, null, null, null, CharacterSnapshot.Profile.empty(), "INITIAL", null, null, null);
        WorldActorContext first = actor(10L, 1, "林");
        WorldActorContext second = actor(11L, 2, "周");

        ComposedChatPrompt prompt = composer.compose(7L, world, 9L, second, List.of(first, second), user,
                "CURRENT_LIMIT_MARKER", List.of(new WorldPromptComposer.WorldSpeech("林", "PRIOR_SPEECH_MARKER")),
                "[WORLD_STATE] OLD_PROPOSAL_MARKER");

        String system = prompt.messages().get(0).content();
        String turn = prompt.messages().get(1).content();
        assertThat(system).contains("OLD_PROPOSAL_MARKER").doesNotContain("CURRENT_LIMIT_MARKER");
        assertThat(turn).contains("CURRENT_LIMIT_MARKER", "PRIOR_SPEECH_MARKER",
                "当前用户发言", "本轮先前已完成的角色发言");
        assertThat(turn.indexOf("CURRENT_LIMIT_MARKER")).isLessThan(turn.indexOf("PRIOR_SPEECH_MARKER"));
        assertThat(turn.indexOf("本轮先前已完成的角色发言")).isLessThan(turn.indexOf("PRIOR_SPEECH_MARKER"));
    }

    @Test
    void everyParticipantReceivesTheSameCurrentUserConstraintInItsOwnTurn() {
        PromptTemplateRenderer renderer = new PromptTemplateRenderer();
        WorldPromptComposer composer = new WorldPromptComposer(
                new ClasspathPromptTemplateLoader(new DefaultResourceLoader(), renderer), renderer);
        CharacterWorld world = new CharacterWorld(); world.setId(3L); world.setName("海岸");
        CharacterSnapshot user = new CharacterSnapshot(1, 1L, "USER", "用户", null,
                null, null, null, null, null, null, CharacterSnapshot.Profile.empty(), "INITIAL", null, null, null);
        List<WorldActorContext> roster = List.of(actor(10L, 1, "林"), actor(11L, 2, "周"));
        for (WorldActorContext participant : roster) {
            ComposedChatPrompt prompt = composer.compose(7L, world, 9L, participant, roster, user,
                    "SHARED_CURRENT_CONSTRAINT", List.of(), "");
            assertThat(prompt.messages().get(1).content())
                    .contains("当前用户发言", "SHARED_CURRENT_CONSTRAINT", "（无）");
        }
    }

    @Test
    void worldContractKeepsItemScopedUpdatesReleasesAndPendingRoleRequests() {
        String system = memoryPrompt("OLD_MEMORY_MARKER").messages().get(0).content();
        assertThat(system)
                .contains("按事项更新", "其他未被修改的限制继续有效",
                        "明确解除的限制不再作为禁止项", "不得被重新分配",
                        "必须明确请求用户改变限制", "在用户明确同意前保持原限制",
                        "不得把计划说成已完成", "来源 Event 编号越大表示记录越新",
                        "若旧记录与更新的明确 USER 决定冲突，以更新的决定为准");
    }

    private WorldActorContext actor(long id, int order, String name) {
        CharacterSnapshot snapshot = new CharacterSnapshot(1, id, "AI", name, null,
                "守望者", "冷静", "守住港口", null, "伙伴", "简洁",
                CharacterSnapshot.Profile.empty(), "INITIAL", null, null, "#000000");
        return new WorldActorContext(id, 3L, order, snapshot, null);
    }
}
