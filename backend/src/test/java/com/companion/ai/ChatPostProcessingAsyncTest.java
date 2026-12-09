package com.companion.ai;

import com.companion.ai.context.ChatContextAssembler;
import com.companion.ai.prompt.ComposedChatPrompt;
import com.companion.chat.ChatMessageLifecycleService;
import com.companion.chat.model.ChatMessageExchange;
import com.companion.character.snapshot.CharacterSnapshot;
import com.companion.service.CharacterRelationshipService;
import com.companion.service.CharacterGrowthService;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ChatPostProcessingAsyncTest {

    @Test
    void completionAndReplySaveDoNotWaitForPostProcessing() throws Exception {
        LlmClient llm = mock(LlmClient.class);
        ChatContextAssembler assembler = mock(ChatContextAssembler.class);
        MemoryEngine memory = mock(MemoryEngine.class);
        ChatMessageLifecycleService lifecycle = mock(ChatMessageLifecycleService.class);
        CharacterRelationshipService relationships = mock(CharacterRelationshipService.class);
        CharacterGrowthService growth = mock(CharacterGrowthService.class);
        when(assembler.assembleCharacter(anyLong(), anyLong(), anyString(), any(), any()))
                .thenReturn(prompt());
        when(llm.streamChat(any(ComposedChatPrompt.class))).thenReturn(Flux.just("ok"));
        when(lifecycle.markStreaming(anyLong())).thenReturn(true);
        when(lifecycle.complete(anyLong(), anyString())).thenReturn(true);

        CountDownLatch postStarted = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        doAnswer(invocation -> {
            postStarted.countDown();
            release.await(10, TimeUnit.SECONDS);
            return null;
        }).when(memory).extractMemory(anyString(), anyString(), anyLong(), anyLong());

        ChatPostProcessor processor = new ChatPostProcessor();
        AiServiceImpl ai = new AiServiceImpl(llm, assembler, memory, lifecycle, relationships, growth, processor);
        CharacterSnapshot character = character();
        AtomicBoolean downstreamCompleted = new AtomicBoolean(false);
        try {
            assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
                String reply = ai.chatStream(1L, 2L, "hi", character,
                                new ChatMessageExchange(3L, 4L, "async-round", true), 123L)
                        .doOnComplete(() -> downstreamCompleted.set(true))
                        .blockLast();
                assertThat(reply).isEqualTo("ok");
            });
        } finally {
            release.countDown();
        }

        assertThat(postStarted.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(downstreamCompleted).isTrue();
        verify(lifecycle).complete(4L, "ok");
        assertThat(processor.awaitIdle(10000)).isTrue();
        verify(memory).extractMemory("hi", "ok", 1L, 123L);
        verify(relationships).evaluateAndUpdate(1L, 123L, "hi", "ok");
        verify(growth).evaluateAndUpdate(eq(1L), eq(123L), isNull());
        processor.shutdown();
    }

    @Test
    void queuedRoundsKeepTheirOwnPostProcessingInputs() throws Exception {
        LlmClient llm = mock(LlmClient.class);
        ChatContextAssembler assembler = mock(ChatContextAssembler.class);
        MemoryEngine memory = mock(MemoryEngine.class);
        ChatMessageLifecycleService lifecycle = mock(ChatMessageLifecycleService.class);
        CharacterRelationshipService relationships = mock(CharacterRelationshipService.class);
        CharacterGrowthService growth = mock(CharacterGrowthService.class);
        when(assembler.assembleCharacter(anyLong(), anyLong(), anyString(), any(), any()))
                .thenReturn(prompt());
        when(llm.streamChat(any(ComposedChatPrompt.class)))
                .thenReturn(Flux.just("reply-one"), Flux.just("reply-two"));
        when(lifecycle.markStreaming(anyLong())).thenReturn(true);
        when(lifecycle.complete(anyLong(), anyString())).thenReturn(true);

        ManualExecutor executor = new ManualExecutor();
        ChatPostProcessor processor = new ChatPostProcessor(executor, false);
        AiServiceImpl ai = new AiServiceImpl(llm, assembler, memory, lifecycle, relationships, growth, processor);
        CharacterSnapshot character = character();

        ai.chatStream(1L, 2L, "first message", character,
                new ChatMessageExchange(3L, 4L, "round-one", true), 123L).blockLast();
        ai.chatStream(1L, 2L, "second message", character,
                new ChatMessageExchange(5L, 6L, "round-two", true), 123L).blockLast();

        assertThat(executor.pending()).isEqualTo(2);
        executor.runAll();

        verify(memory).extractMemory("first message", "reply-one", 1L, 123L);
        verify(memory).extractMemory("second message", "reply-two", 1L, 123L);
        verify(relationships).evaluateAndUpdate(1L, 123L, "first message", "reply-one");
        verify(relationships).evaluateAndUpdate(1L, 123L, "second message", "reply-two");
        verify(lifecycle).complete(4L, "reply-one");
        verify(lifecycle).complete(6L, "reply-two");
    }

    @Test
    void rejectedPostProcessingLeavesSavedReplyAndCompletionIntact() throws Exception {
        ThreadPoolExecutor saturated = new ThreadPoolExecutor(
                1, 1, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(1),
                new ThreadPoolExecutor.AbortPolicy()
        );
        CountDownLatch release = new CountDownLatch(1);
        saturated.execute(() -> {
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        });
        saturated.execute(() -> { });

        ChatPostProcessor processor = new ChatPostProcessor(saturated, false);
        LlmClient llm = mock(LlmClient.class);
        ChatContextAssembler assembler = mock(ChatContextAssembler.class);
        MemoryEngine memory = mock(MemoryEngine.class);
        ChatMessageLifecycleService lifecycle = mock(ChatMessageLifecycleService.class);
        CharacterRelationshipService relationships = mock(CharacterRelationshipService.class);
        when(assembler.assemble(anyLong(), anyLong(), anyString(), any(), any())).thenReturn(prompt());
        when(llm.streamChat(any(ComposedChatPrompt.class))).thenReturn(Flux.just("ok"));
        when(lifecycle.markStreaming(anyLong())).thenReturn(true);
        when(lifecycle.complete(anyLong(), anyString())).thenReturn(true);
        AiServiceImpl ai = new AiServiceImpl(llm, assembler, memory, lifecycle, relationships, processor);

        try {
            assertThat(ai.chatStream(1L, 2L, "hi", new com.companion.entity.Personality(),
                            new ChatMessageExchange(3L, 4L, "rejected-round", true))
                    .blockLast()).isEqualTo("ok");
        } finally {
            release.countDown();
            saturated.shutdown();
            saturated.awaitTermination(5, TimeUnit.SECONDS);
        }

        verify(lifecycle).complete(4L, "ok");
        verify(memory, never()).extractMemory(anyString(), anyString(), anyLong());
    }

    @Test
    void submissionAfterShutdownIsSkippedWithoutFailingCompletion() throws Exception {
        ChatPostProcessor processor = new ChatPostProcessor();
        processor.shutdown();

        LlmClient llm = mock(LlmClient.class);
        ChatContextAssembler assembler = mock(ChatContextAssembler.class);
        MemoryEngine memory = mock(MemoryEngine.class);
        ChatMessageLifecycleService lifecycle = mock(ChatMessageLifecycleService.class);
        CharacterRelationshipService relationships = mock(CharacterRelationshipService.class);
        when(assembler.assemble(anyLong(), anyLong(), anyString(), any(), any())).thenReturn(prompt());
        when(llm.streamChat(any(ComposedChatPrompt.class))).thenReturn(Flux.just("ok"));
        when(lifecycle.markStreaming(anyLong())).thenReturn(true);
        when(lifecycle.complete(anyLong(), anyString())).thenReturn(true);
        AiServiceImpl ai = new AiServiceImpl(llm, assembler, memory, lifecycle, relationships, processor);

        assertThat(ai.chatStream(1L, 2L, "hi", new com.companion.entity.Personality(),
                        new ChatMessageExchange(3L, 4L, "shutdown-round", true))
                .blockLast()).isEqualTo("ok");
        verify(lifecycle).complete(4L, "ok");
        verify(memory, never()).extractMemory(anyString(), anyString(), anyLong());
    }

    private static ComposedChatPrompt prompt() {
        return new ComposedChatPrompt(List.of(), java.util.Map.of());
    }

    private static CharacterSnapshot character() {
        CharacterSnapshot character = mock(CharacterSnapshot.class);
        when(character.sourceCharacterId()).thenReturn(123L);
        return character;
    }

    private static final class ManualExecutor implements Executor {
        private final List<Runnable> tasks = new ArrayList<>();

        @Override
        public void execute(Runnable command) {
            tasks.add(command);
        }

        int pending() {
            return tasks.size();
        }

        void runAll() {
            List<Runnable> queued = new ArrayList<>(tasks);
            tasks.clear();
            queued.forEach(Runnable::run);
        }
    }
}
