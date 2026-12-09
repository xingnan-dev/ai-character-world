package com.companion.ai.memory;

import com.companion.ai.LlmClient;
import com.companion.ai.model.LlmResponse;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LlmMemoryExtractorTest {
    private final LlmClient client = Mockito.mock(LlmClient.class);
    private final LlmMemoryExtractor extractor = new LlmMemoryExtractor(client);

    @Test void parsesValidJson() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"USER_FACT\",\"key\":\"profile.name\",\"value\":\"小明\",\"evidence\":\"我叫小明\",\"confidence\":0.9,\"importance\":0.8}]}", "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("我叫小明", "");
        assertEquals(1, result.size());
        assertEquals("profile.name", result.get(0).memoryKey());
        assertEquals("小明", result.get(0).value());
    }

    @Test void malformedJsonIsSafe() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("not-json", "mock", "m", "stop", null, null));
        assertTrue(extractor.extract("hello", "").isEmpty());
    }

    @Test void emptyResultIsEmpty() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[]}", "mock", "m", "stop", null, null));
        assertTrue(extractor.extract("hello", "").isEmpty());
    }

    @Test void providerFailureIsSafe() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenThrow(new RuntimeException("provider down"));
        assertDoesNotThrow(() -> assertTrue(extractor.extract("hello", "").isEmpty()));
    }

    @Test void questionsAndFictionNeverRequestFactExtraction() {
        assertTrue(extractor.extract("你还记得我的名字和代号吗？", "").isEmpty());
        assertTrue(extractor.extract("如果我住在月球会怎样？小说角色台词是我叫月影99", "").isEmpty());
        Mockito.verifyNoInteractions(client);
    }

    @Test void explicitPreferenceCorrectionBecomesSingleValuedUpdate() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"beverage_preference\",\"value\":\"喜欢喝茶\","
                        + "\"evidence\":\"更正一下，我现在喜欢喝茶\",\"confidence\":0.9,"
                        + "\"supersedes_previous\":true}]}", "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("更正一下，我现在喜欢喝茶。", "");
        assertEquals(1, result.size());
        assertTrue(result.get(0).singleValued());
    }

    @Test void preferenceCorrectionCueIsHonoredEvenWithoutModelFlag() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"beverage_preference\",\"value\":\"不再喜欢喝白水\","
                        + "\"evidence\":\"不再喜欢喝白水了\",\"confidence\":0.9}]}", "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("不再喜欢喝白水了。", "");
        assertEquals(1, result.size());
        assertTrue(result.get(0).singleValued());
    }

    @Test void additionalPreferenceStaysMultiValued() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"hobby\",\"value\":\"绘画\","
                        + "\"evidence\":\"我也喜欢绘画\",\"confidence\":0.9}]}", "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("我也喜欢绘画。", "");
        assertEquals(1, result.size());
        assertFalse(result.get(0).singleValued());
    }

    @Test void rejectsInventedValuesAndMissingOrLowConfidenceEvidence() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":["
                        + "{\"key\":\"name\",\"value\":\"星辰\",\"evidence\":\"我叫小明\",\"confidence\":1},"
                        + "{\"key\":\"name\",\"value\":\"小明\",\"confidence\":1},"
                        + "{\"key\":\"name\",\"value\":\"小明\",\"evidence\":\"我叫小明\",\"confidence\":0.2}"
                        + "]}", "mock", "m", "stop", null, null));
        assertTrue(extractor.extract("我叫小明", "").isEmpty());
    }

    @Test void reasonNotPresentInUserTextCannotExpandStatedPreference() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"dislikes_plain_water\",\"value\":\"不喜欢喝白水，因为没味道\","
                        + "\"evidence\":\"我不喜欢喝白水\",\"confidence\":0.95}]}",
                        "mock", "m", "stop", null, null));
        assertTrue(extractor.extract("我不喜欢喝白水。", "").isEmpty());
    }

    @Test void assistantProposedReasonCannotBecomeUserMemory() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"water_reason\",\"value\":\"觉得白水没味道\","
                        + "\"evidence\":\"我不喜欢喝白水\",\"confidence\":0.95}]}",
                        "mock", "m", "stop", null, null));
        assertTrue(extractor.extract("我不喜欢喝白水。", "").isEmpty());
    }

    @Test void paraphraseWithoutVerbatimSourceCannotAddDetails() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"water_preference\",\"value\":\"不爱喝没味道的水\","
                        + "\"evidence\":\"我不喜欢喝白水\",\"confidence\":0.95}]}",
                        "mock", "m", "stop", null, null));
        assertTrue(extractor.extract("我不喜欢喝白水。", "").isEmpty());
    }

    @Test void explicitlyStatedReasonIsRetainedVerbatim() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"water_preference\",\"value\":\"不喜欢喝白水，因为没味道\","
                        + "\"evidence\":\"我不喜欢喝白水，因为没味道\",\"confidence\":0.95}]}",
                        "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("我不喜欢喝白水，因为没味道。", "");
        assertEquals(1, result.size());
        assertEquals("不喜欢喝白水，因为没味道", result.get(0).value());
    }

    @Test void explicitReasonIsRecoveredWhenModelDropsItFromValueButEvidenceHasIt() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"water_preference\",\"value\":\"不喜欢喝白水\","
                        + "\"evidence\":\"我不喜欢喝白水，因为觉得没味道\",\"confidence\":0.95}]}",
                        "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("我不喜欢喝白水，因为觉得没味道。", "");
        assertEquals(1, result.size());
        assertEquals("我不喜欢喝白水，因为觉得没味道", result.get(0).value());
    }

    @Test void explicitReasonIsRecoveredFromUserTextWhenEvidenceDropsIt() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"water_preference\",\"value\":\"不喜欢喝白水\","
                        + "\"evidence\":\"我不喜欢喝白水\",\"confidence\":0.95}]}",
                        "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("我不喜欢喝白水，因为觉得没味道。", "");
        assertEquals(1, result.size());
        assertEquals("我不喜欢喝白水，因为觉得没味道", result.get(0).value());
    }

    @Test void explicitReasonDoesNotAttachToUnrelatedSentence() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[{\"type\":\"PREFERENCE\","
                        + "\"key\":\"water_preference\",\"value\":\"不喜欢喝白水\","
                        + "\"evidence\":\"我不喜欢喝白水\",\"confidence\":0.95}]}",
                        "mock", "m", "stop", null, null));
        List<ExtractedMemory> result = extractor.extract("我不喜欢喝白水。今天有点累，因为工作很多。", "");
        assertEquals(1, result.size());
        assertEquals("不喜欢喝白水", result.get(0).value());
    }

    @Test void extractionPromptRequiresPreservingExplicitReasons() {
        Mockito.when(client.complete(Mockito.anyString(), Mockito.anyString(), Mockito.anyInt()))
                .thenReturn(new LlmResponse("{\"memories\":[]}", "mock", "m", "stop", null, null));
        extractor.extract("我不喜欢喝白水，因为觉得没味道。", "");
        var prompt = org.mockito.ArgumentCaptor.forClass(String.class);
        Mockito.verify(client).complete(Mockito.anyString(), prompt.capture(), Mockito.anyInt());
        assertTrue(prompt.getValue().contains("preserve that reason verbatim"));
    }
}
