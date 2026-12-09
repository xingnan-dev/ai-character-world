package com.companion.ai;

import com.companion.entity.Personality;
import com.companion.ai.exception.LlmProviderException;
import com.companion.ai.context.ChatContextAssembler;
import com.companion.ai.prompt.ComposedChatPrompt;
import com.companion.chat.ChatMessageLifecycleService;
import com.companion.chat.model.ChatMessageExchange;
import com.companion.character.snapshot.CharacterSnapshot;
import com.companion.service.CharacterRelationshipService;
import com.companion.service.CharacterGrowthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.core.publisher.Flux;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class AiServiceImpl implements AiService {

    private final LlmClient llmClient;
    private final ChatContextAssembler chatContextAssembler;
    private final MemoryEngine memoryEngine;
    private final ChatMessageLifecycleService chatMessageLifecycleService;
    private final CharacterRelationshipService relationshipService;
    private final CharacterGrowthService growthService;
    private final ChatPostProcessor postProcessor;

    public AiServiceImpl(LlmClient llmClient, ChatContextAssembler chatContextAssembler, MemoryEngine memoryEngine,
                         ChatMessageLifecycleService lifecycle, CharacterRelationshipService relationshipService,
                         ChatPostProcessor postProcessor) {
        this(llmClient, chatContextAssembler, memoryEngine, lifecycle, relationshipService, null, postProcessor);
    }

    @Autowired
    public AiServiceImpl(LlmClient llmClient, ChatContextAssembler chatContextAssembler, MemoryEngine memoryEngine,
                         ChatMessageLifecycleService lifecycle, CharacterRelationshipService relationshipService,
                         CharacterGrowthService growthService, ChatPostProcessor postProcessor) {
        this.llmClient=llmClient; this.chatContextAssembler=chatContextAssembler; this.memoryEngine=memoryEngine;
        this.chatMessageLifecycleService=lifecycle; this.relationshipService=relationshipService; this.growthService=growthService;
        this.postProcessor=postProcessor;
    }

    @Override
    public Flux<String> chatStream(Long userId, Long sessionId, String userMessage,
                                   Personality personality, ChatMessageExchange exchange) {
        return chatStream(userId, sessionId, userMessage, personality, exchange, null);
    }

    @Override
    public Flux<String> chatStream(Long userId, Long sessionId, String userMessage,
                                   Personality personality, ChatMessageExchange exchange, Long characterId) {
        StringBuilder responseBuffer = new StringBuilder();
        AtomicBoolean streamingStarted = new AtomicBoolean(false);
        ChatTiming timing = new ChatTiming();

        return Flux.defer(() -> {
            ComposedChatPrompt prompt = chatContextAssembler.assemble(
                    userId, sessionId, userMessage, personality, exchange
            );

            return llmClient.streamChat(prompt)
                    .doOnNext(token -> {
                        ensureStreaming(exchange.assistantMessageId(), streamingStarted);
                        responseBuffer.append(token);
                        timing.onToken(exchange, userId, sessionId);
                    })
                    .doOnComplete(() -> {
                        ensureStreaming(exchange.assistantMessageId(), streamingStarted);
                        long providerCompleteAt = System.nanoTime();
                        timing.logProviderComplete(providerCompleteAt, exchange, userId, sessionId);
                        String aiResponse = responseBuffer.toString();
                        long saveStartedAt = System.nanoTime();
                        if (!chatMessageLifecycleService.complete(exchange.assistantMessageId(), aiResponse)) {
                            throw new IllegalStateException("Unable to complete assistant message lifecycle");
                        }
                        timing.logSaved(saveStartedAt, exchange, userId, sessionId);
                        submitPostProcessing(timing, exchange, userId, sessionId, userMessage, aiResponse,
                                characterId, null, providerCompleteAt);
                    });
        }).doOnError(error -> {
            ensureStreaming(exchange.assistantMessageId(), streamingStarted);
            String code = errorCode(error);
            chatMessageLifecycleService.fail(
                    exchange.assistantMessageId(), code, responseBuffer.toString()
            );
            log.error("Stream chat failed for sessionId={}, errorCode={}", sessionId, code);
        }).doOnCancel(() -> {
            ensureStreaming(exchange.assistantMessageId(), streamingStarted);
            chatMessageLifecycleService.cancel(exchange.assistantMessageId());
        });
    }

    @Override
    public Flux<String> chatStream(Long userId, Long sessionId, String userMessage,
                                   CharacterSnapshot character, ChatMessageExchange exchange) {
        return chatStream(userId, sessionId, userMessage, character, exchange, character == null ? null : character.sourceCharacterId());
    }

    @Override
    public Flux<String> chatStream(Long userId, Long sessionId, String userMessage,
                                   CharacterSnapshot character, ChatMessageExchange exchange, Long characterId) {
        return stream(userId, sessionId, userMessage, exchange, characterId,
                character,
                () -> chatContextAssembler.assembleCharacter(
                        userId, sessionId, userMessage, character, exchange));
    }

    private Flux<String> stream(Long userId, Long sessionId, String userMessage,
                                ChatMessageExchange exchange,
                                Long characterId,
                                CharacterSnapshot character,
                                java.util.function.Supplier<ComposedChatPrompt> promptSupplier) {
        StringBuilder responseBuffer = new StringBuilder();
        AtomicBoolean streamingStarted = new AtomicBoolean(false);
        ChatTiming timing = new ChatTiming();
        return Flux.defer(() -> llmClient.streamChat(promptSupplier.get())
                .doOnNext(token -> {
                    ensureStreaming(exchange.assistantMessageId(), streamingStarted);
                    responseBuffer.append(token);
                    timing.onToken(exchange, userId, sessionId);
                })
                .doOnComplete(() -> {
                    ensureStreaming(exchange.assistantMessageId(), streamingStarted);
                    long providerCompleteAt = System.nanoTime();
                    timing.logProviderComplete(providerCompleteAt, exchange, userId, sessionId);
                    String response = responseBuffer.toString();
                    long saveStartedAt = System.nanoTime();
                    if (!chatMessageLifecycleService.complete(exchange.assistantMessageId(), response)) {
                        throw new IllegalStateException("Unable to complete assistant message lifecycle");
                    }
                    timing.logSaved(saveStartedAt, exchange, userId, sessionId);
                    submitPostProcessing(timing, exchange, userId, sessionId, userMessage, response,
                            characterId, character, providerCompleteAt);
                }))
                .doOnError(error -> {
                    ensureStreaming(exchange.assistantMessageId(), streamingStarted);
                    chatMessageLifecycleService.fail(exchange.assistantMessageId(), errorCode(error), responseBuffer.toString());
                    log.error("Stream chat failed for sessionId={}, errorCode={}", sessionId, errorCode(error));
                })
                .doOnCancel(() -> { ensureStreaming(exchange.assistantMessageId(), streamingStarted); chatMessageLifecycleService.cancel(exchange.assistantMessageId()); });
    }

    private void submitPostProcessing(ChatTiming timing, ChatMessageExchange exchange,
                                      Long userId, Long sessionId, String userMessage, String response,
                                      Long characterId, CharacterSnapshot character, long providerCompleteAt) {
        boolean accepted = postProcessor.submit(
                exchange.requestId(), userId, sessionId, exchange.assistantMessageId(),
                () -> runPostProcessing(timing, exchange, userId, sessionId, userMessage, response,
                        characterId, character, providerCompleteAt)
        );
        timing.logPostProcessSubmitted(providerCompleteAt, exchange, accepted);
    }

    private void runPostProcessing(ChatTiming timing, ChatMessageExchange exchange,
                                   Long userId, Long sessionId, String userMessage, String response,
                                   Long characterId, CharacterSnapshot character, long providerCompleteAt) {
        long memoryStartedAt = System.nanoTime();
        try {
            memoryEngine.extractMemory(userMessage, response, userId, characterId);
        } catch (Exception error) {
            log.warn("Failed to extract memory for userId={}: {}", userId, error.getMessage());
        } finally {
            timing.logStage("memory", memoryStartedAt, exchange);
        }
        if (characterId != null) {
            long relationshipStartedAt = System.nanoTime();
            try {
                relationshipService.evaluateAndUpdate(userId, characterId, userMessage, response);
            } catch (Exception error) {
                log.warn("Failed to update relationship for userId={}, characterId={}: {}",
                        userId, characterId, error.getMessage());
            } finally {
                timing.logStage("relationship", relationshipStartedAt, exchange);
            }
            long growthStartedAt = System.nanoTime();
            try {
                if (growthService != null) {
                    growthService.evaluateAndUpdate(userId, characterId,
                            chatContextAssembler.growthEvaluationContext(userId, character, userMessage, response));
                }
            } catch (Exception error) {
                log.warn("Failed to update growth for userId={}, characterId={}: {}",
                        userId, characterId, error.getMessage());
            } finally {
                timing.logStage("growth", growthStartedAt, exchange);
            }
        }
        timing.logPostProcessDone(providerCompleteAt, exchange, userId, sessionId);
    }

    private void ensureStreaming(Long assistantMessageId, AtomicBoolean streamingStarted) {
        if (streamingStarted.compareAndSet(false, true)) {
            if (!chatMessageLifecycleService.markStreaming(assistantMessageId)) {
                throw new IllegalStateException("Unable to start assistant message lifecycle");
            }
        }
    }

    private String errorCode(Throwable error) {
        if (error instanceof LlmProviderException providerException) {
            return providerException.getErrorType().name();
        }
        return "INTERNAL_ERROR";
    }

    /**
     * Stage timing for one chat exchange. Only IDs, stage names and durations are logged;
     * message bodies are never logged.
     */
    private static final class ChatTiming {
        private static final long NO_TOKEN = Long.MIN_VALUE;
        private final long startedAt = System.nanoTime();
        private volatile long firstTokenAt = NO_TOKEN;
        private volatile long lastTokenAt = NO_TOKEN;
        private final AtomicInteger tokenCount = new AtomicInteger();
        private final AtomicBoolean firstTokenLogged = new AtomicBoolean(false);

        void onToken(ChatMessageExchange exchange, Long userId, Long sessionId) {
            long now = System.nanoTime();
            if (firstTokenAt == NO_TOKEN) {
                firstTokenAt = now;
            }
            lastTokenAt = now;
            tokenCount.incrementAndGet();
            if (firstTokenLogged.compareAndSet(false, true)) {
                log.info("CHAT_TIMING first_token requestId={} assistantMessageId={} userId={} sessionId={} firstTokenMs={}",
                        exchange.requestId(), exchange.assistantMessageId(), userId, sessionId, elapsedMs(startedAt, now));
            }
        }

        void logProviderComplete(long completedAt, ChatMessageExchange exchange, Long userId, Long sessionId) {
            long first = firstTokenAt == NO_TOKEN ? completedAt : firstTokenAt;
            long last = lastTokenAt == NO_TOKEN ? completedAt : lastTokenAt;
            log.info("CHAT_TIMING provider_complete requestId={} assistantMessageId={} userId={} sessionId={} tokens={} firstTokenMs={} generationMs={} lastTokenGapMs={} totalMs={}",
                    exchange.requestId(), exchange.assistantMessageId(), userId, sessionId, tokenCount.get(),
                    elapsedMs(startedAt, first), elapsedMs(first, completedAt),
                    elapsedMs(last, completedAt), elapsedMs(startedAt, completedAt));
        }

        void logSaved(long saveStartedAt, ChatMessageExchange exchange, Long userId, Long sessionId) {
            log.info("CHAT_TIMING reply_saved requestId={} assistantMessageId={} userId={} sessionId={} saveMs={} totalMs={}",
                    exchange.requestId(), exchange.assistantMessageId(), userId, sessionId,
                    elapsedMs(saveStartedAt, System.nanoTime()), elapsedMs(startedAt, System.nanoTime()));
        }

        void logStage(String stage, long stageStartedAt, ChatMessageExchange exchange) {
            log.info("CHAT_TIMING {}_done requestId={} assistantMessageId={} ms={}",
                    stage, exchange.requestId(), exchange.assistantMessageId(),
                    elapsedMs(stageStartedAt, System.nanoTime()));
        }

        void logPostProcessSubmitted(long providerCompleteAt, ChatMessageExchange exchange, boolean accepted) {
            log.info("CHAT_TIMING postprocess_submitted requestId={} assistantMessageId={} accepted={} sinceProviderCompleteMs={}",
                    exchange.requestId(), exchange.assistantMessageId(), accepted,
                    elapsedMs(providerCompleteAt, System.nanoTime()));
        }

        void logPostProcessDone(long providerCompleteAt, ChatMessageExchange exchange, Long userId, Long sessionId) {
            log.info("CHAT_TIMING postprocess_done requestId={} assistantMessageId={} userId={} sessionId={} sinceProviderCompleteMs={} totalMs={}",
                    exchange.requestId(), exchange.assistantMessageId(), userId, sessionId,
                    elapsedMs(providerCompleteAt, System.nanoTime()), elapsedMs(startedAt, System.nanoTime()));
        }

        private static long elapsedMs(long fromNanos, long toNanos) {
            return TimeUnit.NANOSECONDS.toMillis(Math.max(0, toNanos - fromNanos));
        }
    }
}
