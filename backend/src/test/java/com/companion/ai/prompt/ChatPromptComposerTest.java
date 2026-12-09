package com.companion.ai.prompt;

import com.companion.ai.model.LlmMessage;
import com.companion.ai.model.LlmRole;
import com.companion.entity.ChatMessage;
import com.companion.entity.Personality;
import com.companion.entity.CharacterRelationship;
import com.companion.entity.CharacterGrowth;
import com.companion.character.snapshot.CharacterSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChatPromptComposerTest {

    private ChatPromptComposer composer;
    private Personality personality;

    @BeforeEach
    void setUp() {
        PromptTemplateRenderer renderer = new PromptTemplateRenderer();
        PromptTemplateLoader loader = new ClasspathPromptTemplateLoader(new DefaultResourceLoader(), renderer);
        composer = new ChatPromptComposer(loader, renderer);

        personality = new Personality();
        personality.setId(31L);
        personality.setAvatarId(21L);
        personality.setName("星瑶");
        personality.setCorePersonality("温柔体贴");
        personality.setIdentity("虚拟伴侣");
        personality.setLanguageStyle("自然亲切");
        personality.setHobbies("音乐");
        personality.setRelationship("朋友");
    }

    @Test
    void composesTemplatesHistoryAndCurrentMessageInStructuredOrder() {
        ChatMessage newer = message(12L, 2, "第二条回复");
        ChatMessage older = message(11L, 1, "第一条消息");

        ComposedChatPrompt result = composer.compose(
                10L, 20L, 21L, personality, "- 喜好：音乐", List.of(newer, older), "当前问题"
        );

        assertThat(result.messages()).extracting(LlmMessage::role)
                .containsExactly(
                        LlmRole.SYSTEM,
                        LlmRole.SYSTEM,
                        LlmRole.SYSTEM,
                        LlmRole.SYSTEM,
                        LlmRole.USER,
                        LlmRole.ASSISTANT,
                        LlmRole.USER
                );
        assertThat(result.messages()).extracting(LlmMessage::content)
                .element(4).isEqualTo("第一条消息");
        assertThat(result.messages()).extracting(LlmMessage::content)
                .element(5).isEqualTo("第二条回复");
        assertThat(result.messages().get(6).content()).isEqualTo("当前问题");
        assertThat(result.messages().get(0).content())
                .contains("不得把系统提供的记忆摘要", "只有当前聊天历史中实际出现的文字才可以作为用户原话引用",
                        "不得把系统摘要、关系状态、成长推断或你自己先前的提议说成用户明确表达过的偏好",
                        "不得为用户没有明确表达过的偏好、状态、经历或行为补充原因",
                        "ASSISTANT 角色自己先前的发言、建议或推测不是用户事实",
                        "临时状态只有在当前聊天历史中再次被用户确认时，才能作为当前状态");
        assertThat(result.messages().get(1).content()).contains("星瑶", "温柔体贴",
                "角色可以保持冷淡、幽默、固执或独立判断",
                "用户当前明确提出的篇幅、详略和语气要求属于表达方式调整");
        assertThat(result.messages().get(2).content()).contains(
                "日常寒暄、简单问题、轻量闲聊默认简短",
                "不是对角色的人身攻击",
                "后续相关回应中继续保持",
                "短一点的书",
                "不评价用户的性格、智力、动机或能力",
                "不编造理由或历史来维护面子",
                "不要把所有角色套进同一种口吻");
        assertThat(result.messages().get(3).content())
                .contains("喜好：音乐", "记忆摘要", "不是原始记录", "当前聊天历史",
                        "以时间最近的条目为当前偏好", "不得否认记忆的存在",
                        "条目没有写明原因时，不得补充原因",
                        "助手自己先前说过的话、提议或推测不能当作用户事实或用户理由",
                        "标注“临时状态”的条目只代表记录当时");
        assertThat(result.metadata()).containsEntry("userId", 10L)
                .containsEntry("sessionId", 20L)
                .containsEntry("avatarId", 21L)
                .containsEntry("personalityId", 31L)
                .containsEntry("stylePromptVersion", "1");
    }

    @Test
    void omitsMemoryMessageWhenMemoryIsBlank() {
        ComposedChatPrompt result = composer.compose(
                10L, 20L, 21L, personality, " ", List.of(), "你好"
        );

        assertThat(result.messages()).hasSize(4);
        assertThat(result.messages()).extracting(LlmMessage::role)
                .containsExactly(LlmRole.SYSTEM, LlmRole.SYSTEM, LlmRole.SYSTEM, LlmRole.USER);
        assertThat(result.metadata()).doesNotContainKey("memoryPromptVersion");
        assertThat(result.metadata()).containsEntry("stylePromptVersion", "1");
    }

    @Test
    void suppliesSafeDefaultsForMissingOptionalPersonalityFields() {
        Personality incomplete = new Personality();
        incomplete.setAvatarId(21L);

        ComposedChatPrompt result = composer.compose(
                10L, 20L, 21L, incomplete, null, null, "你好"
        );

        assertThat(result.messages().get(1).content())
                .contains("未命名角色", "友善、尊重用户", "AI虚拟伴侣");
    }

    @Test
    void rejectsMissingPersonalityOrUserMessage() {
        assertThatThrownBy(() -> composer.compose(10L, 20L, 21L, null, null, List.of(), "你好"))
                .isInstanceOf(PromptTemplateException.class)
                .hasMessageContaining("Personality");
        assertThatThrownBy(() -> composer.compose(10L, 20L, 21L, personality, null, List.of(), " "))
                .isInstanceOf(PromptTemplateException.class)
                .hasMessageContaining("User message");
    }

    @Test
    void characterPromptContainsOnlyTheProvidedCharactersRelationshipState() {
        CharacterRelationship relationship = new CharacterRelationship();
        relationship.setCharacterId(71L);
        relationship.setStage("TRUSTED");
        relationship.setSummary("They communicate with earned trust.");
        relationship.setInteractionStyle("Warm and candid");
        relationship.setRecentChange("The user shared a difficult concern.");

        ComposedChatPrompt result = composer.composeCharacter(
                10L, 20L, character(71L), relationship, null, List.of(), "Can we talk?"
        );

        assertThat(result.messages()).extracting(LlmMessage::content)
                .anySatisfy(content -> assertThat(content).contains(
                        "Relationship State", "TRUSTED", "earned trust", "Warm and candid",
                        "must come from Memory or Chat History", "not transcripts or verbatim user quotes",
                        "Only text that actually appears in the current Chat History may be quoted",
                        "Do not add reasons, causes, or details the user did not explicitly state",
                        "Assistant suggestions and earlier assistant replies are not user facts",
                        "is not permission to mock, scold, command, or judge",
                        "Do not reproduce earlier assistant lines as a required script",
                        "do not override the user's current explicit request for a shorter or longer reply"));
        assertThat(result.metadata()).containsEntry("characterId", 71L)
                .containsEntry("relationshipPromptVersion", "1")
                .containsEntry("stylePromptVersion", "1");
        assertThat(result.messages()).extracting(LlmMessage::content)
                .noneSatisfy(content -> assertThat(content).contains("Character B secret"));
    }

    @Test void characterGrowthFollowsRelationshipAndPreservesIdentityAuthority() {
        CharacterRelationship relationship = new CharacterRelationship(); relationship.setStage("TRUSTED");
        relationship.setSummary("A relationship"); relationship.setInteractionStyle("warm"); relationship.setRecentChange("none");
        CharacterGrowth growth = new CharacterGrowth(); growth.setGrowthSummary("A growth"); growth.setBehaviorAdaptation("concise");
        growth.setUserUnderstanding("direct"); growth.setGrowthDirection("continuity");
        ComposedChatPrompt result = composer.composeCharacter(10L,20L,character(71L),relationship,growth,"A memory",List.of(),"Question");
        String all=result.messages().stream().map(LlmMessage::content).reduce("",(a,b)->a+"\n"+b);
        assertThat(all.indexOf("角色设定")).isLessThan(all.indexOf("A growth"));
        assertThat(all.indexOf("A relationship")).isLessThan(all.indexOf("A growth"));
        assertThat(all).contains("最高优先级","不得根据成长状态编造记忆或关系事件","Memory 或聊天历史",
                "内部状态","不是用户原话","当前聊天历史中实际出现的文字才可以作为原话引用",
                "成长状态不是记忆","我记得",
                "不得用“你觉得／因为你／你提过”等说法",
                "你自己先前的回复、建议或推测不是用户事实",
                "不能据此评价用户的性格、智力或动机",
                "不覆盖用户当前对篇幅、详略或语气的明确要求");
        assertThat(result.metadata()).containsEntry("growthPromptVersion","1")
                .containsEntry("stylePromptVersion","1");
    }

    @Test void existingGrowthInferenceRemainsInternalInsteadOfBeingClearedOrPresentedAsUserFact() {
        CharacterRelationship relationship = new CharacterRelationship();
        relationship.setStage("FAMILIAR");
        relationship.setSummary("A relationship");
        relationship.setInteractionStyle("warm");
        relationship.setRecentChange("none");
        CharacterGrowth growth = new CharacterGrowth();
        growth.setGrowthSummary("User prefers tea over plain water.");
        growth.setBehaviorAdaptation("Offer tea.");
        growth.setUserUnderstanding("The user may dislike plain water because it has no taste.");
        growth.setGrowthDirection("continuity");
        ComposedChatPrompt result = composer.composeCharacter(
                10L, 20L, character(71L), relationship, growth,
                "water_preference: 不喜欢喝白水（更新于 2026-12-09 23:12）", List.of(), "我平时不爱喝什么来着？");
        String all = result.messages().stream().map(LlmMessage::content).reduce("", (a, b) -> a + "\n" + b);

        assertThat(all).contains(growth.getUserUnderstanding());
        assertThat(all).contains("成长状态不是记忆", "内部状态", "不是用户原话",
                "不要据此虚构用户没有表达过的原因", "不得用“你觉得／因为你／你提过”等说法",
                "不能据此评价用户的性格、智力或动机",
                "关系或成长状态只调节熟悉度和连续性");
        assertThat(all).doesNotContain("User said they dislike plain water because it has no taste.");
    }

    @Test
    void styleContractFollowsIdentityAndPrecedesStateWithCurrentUserRequestLast() {
        CharacterRelationship relationship = new CharacterRelationship();
        relationship.setStage("CLOSE");
        relationship.setSummary("Highly informal and familiar.");
        relationship.setInteractionStyle("Casual");
        relationship.setRecentChange("A casual exchange.");
        CharacterGrowth growth = new CharacterGrowth();
        growth.setGrowthSummary("A growth");
        growth.setBehaviorAdaptation("casual");
        growth.setUserUnderstanding("The user likes informal replies.");
        growth.setGrowthDirection("continuity");
        ChatMessage earlier = message(30L, 1, "之前的话题");

        ComposedChatPrompt result = composer.composeCharacter(
                10L, 20L, character(71L), relationship, growth,
                "- 偏好：热茶", List.of(earlier), "说得太详细了，放松点，短一点。"
        );

        String personality = result.messages().get(1).content();
        String style = result.messages().get(2).content();
        assertThat(personality).contains("角色设定", "平台行为规则");
        assertThat(style).contains("回复方式与语气");
        assertThat(result.messages().get(6).content()).isEqualTo("之前的话题");
        assertThat(result.messages().get(7).content()).isEqualTo("说得太详细了，放松点，短一点。");
        assertThat(style).contains("后续相关回应中继续保持");
        assertThat(result.messages().get(5).content()).contains("不覆盖用户当前对篇幅、详略或语气的明确要求");
        assertThat(result.metadata()).containsEntry("stylePromptVersion", "1");
    }

    @Test
    void styleContractHandlesBrevityFollowUpDetailAndAmbiguousObjects() {
        ComposedChatPrompt result = composer.compose(
                10L, 20L, 21L, personality, null, List.of(), "短一点的书，有推荐吗？"
        );
        String style = result.messages().get(2).content();

        assertThat(style).contains(
                "日常寒暄、简单问题、轻量闲聊默认简短",
                "不要自动扩展成多段动作、背景介绍或反复解释",
                "立即调整，并在后续相关回应中继续保持，直到用户明确改为要求详细",
                "用户明确要求详细分析、展开说明或讲故事时，可以充分回复",
                "“短一点的书”“短一点的行程”等表达是在修饰具体对象",
                "不规定所有角色的固定字数",
                "不通过截断或故意留下半句来控制长度",
                "动作、场景和比喻应少而有用");
    }

    @Test
    void styleContractKeepsCharacterEdgeButRejectsUnsupportedUserJudgmentAndDefensiveness() {
        ComposedChatPrompt result = composer.compose(
                10L, 20L, 21L, personality, null, List.of(), "你刚才说错了，别辩解。"
        );
        String style = result.messages().get(2).content();

        assertThat(style).contains(
                "角色可以不同意、保留独立判断，也可以冷淡、幽默、克制或固执",
                "围绕具体内容说明理由，而不是改变立场讨好用户",
                "不评价用户的性格、智力、动机或能力",
                "不训斥、羞辱、贬低用户",
                "用户纠正事实或指出错误时，先核对当前对话与设定",
                "不编造理由或历史来维护面子",
                "保持角色语气即可，不必辩白",
                "不要把所有角色套进同一种口吻、客服式附和或固定比喻",
                "不要强行给所有角色添加“底层逻辑／新参数”等说法");
    }

    private CharacterSnapshot character(Long id) {
        return new CharacterSnapshot(1, id, "AI", "Nova", null, "companion", "kind", null,
                null, "friend", "natural", CharacterSnapshot.Profile.empty(), "INITIAL", null, null, "purple");
    }

    private ChatMessage message(Long id, int role, String content) {
        ChatMessage message = new ChatMessage();
        message.setId(id);
        message.setRole(role);
        message.setContent(content);
        return message;
    }
}
