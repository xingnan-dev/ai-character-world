package com.companion.chat;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.companion.chat.model.ChatMessageExchange;
import com.companion.entity.ChatMessage;
import com.companion.entity.enums.ChatMessageStatus;
import com.companion.mapper.ChatMessageMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("soft-delete-test")
class ChatMessageLifecycleRaceIntegrationTest {

    private static final long SESSION_ID = 68001L;

    @Autowired
    private ChatMessageLifecycleService lifecycleService;

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Test
    void racingCompletionAndCancellationLeaveOneConsistentTerminalState() throws Exception {
        String requestId = "race-" + UUID.randomUUID();
        ChatMessageExchange exchange = lifecycleService.createExchange(
                SESSION_ID, "race message", requestId
        );
        assertThat(lifecycleService.markStreaming(exchange.assistantMessageId())).isTrue();

        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> completion = pool.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return lifecycleService.complete(exchange.assistantMessageId(), "race reply");
            });
            Future<Boolean> cancellation = pool.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return lifecycleService.cancel(exchange.assistantMessageId());
            });

            boolean completed = completion.get(10, TimeUnit.SECONDS);
            boolean cancelled = cancellation.get(10, TimeUnit.SECONDS);
            assertThat(completed ^ cancelled).isTrue();

            ChatMessage saved = chatMessageMapper.selectById(exchange.assistantMessageId());
            if (completed) {
                assertThat(saved.getStatus()).isEqualTo(ChatMessageStatus.COMPLETED.getCode());
                assertThat(saved.getContent()).isEqualTo("race reply");
                assertThat(saved.getCompletionTime()).isNotNull();
                assertThat(lifecycleService.cancel(exchange.assistantMessageId())).isFalse();
            } else {
                assertThat(saved.getStatus()).isEqualTo(ChatMessageStatus.CANCELLED.getCode());
                assertThat(saved.getCompletionTime()).isNotNull();
                assertThat(lifecycleService.complete(exchange.assistantMessageId(), "late reply")).isFalse();
            }
        } finally {
            pool.shutdownNow();
            chatMessageMapper.delete(
                    new LambdaQueryWrapper<ChatMessage>()
                            .eq(ChatMessage::getSessionId, SESSION_ID)
                            .eq(ChatMessage::getRequestId, requestId)
            );
        }
    }
}
