package com.companion.ai;

import com.companion.ai.config.LlmProperties;
import com.companion.ai.memory.MemoryRetrievalScorer;
import com.companion.ai.memory.RuleBasedMemoryExtractor;
import com.companion.entity.UserMemory;
import com.companion.mapper.UserMemoryMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MemoryEngineScopeTest {
    private final UserMemoryMapper mapper = Mockito.mock(UserMemoryMapper.class);
    private final MemoryEngine engine = new MemoryEngine(mapper, new RuleBasedMemoryExtractor(), new MemoryRetrievalScorer(), new LlmProperties());

    private UserMemory memory(Long character, String value, float importance) {
        UserMemory m = new UserMemory(); m.setUserId(1L); m.setCharacterId(character); m.setMemoryKey("profile.name"); m.setValue(value); m.setImportance(importance); m.setStatus(1); m.setLastAccessTime(LocalDateTime.now()); return m;
    }

    @Test void characterScopeIncludesGlobalAndOwnButNotOther() {
        Mockito.when(mapper.selectList(Mockito.any())).thenReturn(List.of(memory(null, "global", .5f), memory(10L, "a", .5f)));
        String context = engine.getMemoryContext(1L, 10L, "我的名字");
        assertTrue(context.contains("global") && context.contains("a"));
        ArgumentCaptor<com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<UserMemory>> query = ArgumentCaptor.forClass(com.baomidou.mybatisplus.core.conditions.query.QueryWrapper.class);
        Mockito.verify(mapper).selectList(query.capture());
        assertTrue(query.getValue().getTargetSql().contains("character_id"));
    }

    @Test void contextualizesMemoryWithUpdateTimeForConflictResolution() {
        UserMemory m = memory(10L, "tea", .8f); m.setMemoryKey("tea_preference");
        m.setUpdateTime(LocalDateTime.of(2026, 12, 9, 22, 0));
        Mockito.when(mapper.selectList(Mockito.any())).thenReturn(List.of(m));
        String context = engine.getMemoryContext(1L, 10L, "我喜欢喝什么茶");
        assertTrue(context.contains("tea_preference: tea"));
        assertTrue(context.contains("更新于 2026-12-09 22:00"));
    }

    @Test void nullCharacterScopeIsSafe() {
        Mockito.when(mapper.selectList(Mockito.any())).thenReturn(List.of());
        assertDoesNotThrow(() -> engine.getMemoryContext(1L, null, "hello"));
    }

    @Test void consolidationQueryKeepsCharacterScope() throws Exception {
        var method = MemoryEngine.class.getDeclaredMethod("saveExtractedMemory", Long.class, Long.class, com.companion.ai.memory.ExtractedMemory.class);
        method.setAccessible(true);
        Mockito.when(mapper.selectOne(Mockito.any())).thenReturn(null);
        method.invoke(engine, 1L, 10L, new com.companion.ai.memory.ExtractedMemory("profile.name", "a", 1, .8f, true));
        ArgumentCaptor<UserMemory> captor = ArgumentCaptor.forClass(UserMemory.class);
        Mockito.verify(mapper).insert(captor.capture());
        assertEquals(10L, captor.getValue().getCharacterId());
    }

    private void save(Long characterId, String key, String value, boolean single) throws Exception {
        var method = MemoryEngine.class.getDeclaredMethod("saveExtractedMemory", Long.class, Long.class, com.companion.ai.memory.ExtractedMemory.class);
        method.setAccessible(true);
        method.invoke(engine, 1L, characterId, new com.companion.ai.memory.ExtractedMemory(key, value, single ? 1 : 2, .8f, single));
    }

    @Test void exactDuplicateUpdatesExistingInsteadOfInserting() throws Exception {
        UserMemory existing = memory(10L, "a", .5f); Mockito.when(mapper.selectOne(Mockito.any())).thenReturn(existing);
        save(10L, "profile.name", "a", true);
        Mockito.verify(mapper).updateById(existing); Mockito.verify(mapper, Mockito.never()).insert(Mockito.any());
    }

    @Test void changedValueUpdatesOnlySameScope() throws Exception {
        UserMemory existing = memory(10L, "old", .5f); Mockito.when(mapper.selectOne(Mockito.any())).thenReturn(existing);
        save(10L, "profile.name", "new", true);
        assertEquals("new", existing.getValue()); Mockito.verify(mapper).updateById(existing);
    }

    @Test void explicitPreferenceCorrectionReplacesPreviousValueForSameKey() throws Exception {
        UserMemory existing = memory(10L, "不喜欢喝白水", .8f);
        Mockito.when(mapper.selectOne(Mockito.any())).thenReturn(existing);
        var method = MemoryEngine.class.getDeclaredMethod("saveExtractedMemory", Long.class, Long.class, com.companion.ai.memory.ExtractedMemory.class);
        method.setAccessible(true);
        method.invoke(engine, 1L, 10L, new com.companion.ai.memory.ExtractedMemory("beverage_preference", "喜欢喝茶", 2, .8f, true));
        assertEquals("喜欢喝茶", existing.getValue());
        Mockito.verify(mapper).updateById(existing);
        Mockito.verify(mapper, Mockito.never()).insert(Mockito.any());
    }

    @Test void preferenceDuplicateUsesValueScopedQuery() throws Exception {
        UserMemory existing = memory(10L, "music", .5f); Mockito.when(mapper.selectOne(Mockito.any())).thenReturn(existing);
        save(10L, "preference.hobby", "music", false);
        Mockito.verify(mapper).updateById(existing); Mockito.verify(mapper, Mockito.never()).insert(Mockito.any());
    }

    @Test void globalAndCharacterScopesDoNotOverwriteEachOther() throws Exception {
        Mockito.when(mapper.selectOne(Mockito.any())).thenReturn(null);
        save(null, "profile.name", "global", true); save(10L, "profile.name", "specific", true);
        var captor = ArgumentCaptor.forClass(UserMemory.class); Mockito.verify(mapper, Mockito.times(2)).insert(captor.capture());
        assertNull(captor.getAllValues().get(0).getCharacterId()); assertEquals(10L, captor.getAllValues().get(1).getCharacterId());
    }

    @Test void recentTransientStateIsLabeledHistoricalNotCurrent() {
        UserMemory m = memory(10L, "今天有点累", .5f);
        m.setMemoryKey("current_state");
        LocalDateTime now = LocalDateTime.now();
        m.setCreateTime(now);
        m.setUpdateTime(now);
        Mockito.when(mapper.selectList(Mockito.any())).thenReturn(List.of(m));

        String context = engine.getMemoryContext(1L, 10L, "我平时不爱喝什么来着？");

        assertTrue(context.contains("current_state: 今天有点累"));
        assertTrue(context.contains("临时状态记录于"));
        assertTrue(context.contains("未经当前对话确认，不得当作当前状态"));
    }

    @Test void transientStateFromAnEarlierDayIsOmittedWithoutDeletingTheRow() {
        UserMemory m = memory(10L, "今天有点累", .5f);
        m.setMemoryKey("current_state");
        LocalDateTime recordedAt = LocalDateTime.now().minusDays(2);
        m.setCreateTime(recordedAt);
        m.setUpdateTime(recordedAt);
        Mockito.when(mapper.selectList(Mockito.any())).thenReturn(List.of(m));

        String context = engine.getMemoryContext(1L, 10L, "你现在累吗？");

        assertFalse(context.contains("current_state"));
        assertFalse(context.contains("今天有点累"));
        Mockito.verify(mapper, Mockito.never()).delete(Mockito.any());
        Mockito.verify(mapper, Mockito.never()).updateById(Mockito.any());
    }

    @Test void explicitlyStatedReasonInSavedPreferenceIsPreservedVerbatim() {
        UserMemory m = memory(10L, "不喜欢喝白水，因为没味道", .6f);
        m.setMemoryKey("water_preference");
        m.setUpdateTime(LocalDateTime.now());
        Mockito.when(mapper.selectList(Mockito.any())).thenReturn(List.of(m));

        String context = engine.getMemoryContext(1L, 10L, "我平时不爱喝什么来着？");

        assertTrue(context.contains("water_preference: 不喜欢喝白水，因为没味道"));
        assertTrue(context.contains("更新于"));
    }
}
