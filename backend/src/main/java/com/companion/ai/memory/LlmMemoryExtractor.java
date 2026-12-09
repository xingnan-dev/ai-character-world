package com.companion.ai.memory;

import com.companion.ai.LlmClient;
import com.companion.ai.json.LlmJsonObjectExtractor;
import com.companion.ai.model.LlmResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class LlmMemoryExtractor {
    private static final int MAX_INPUT = 4000;
    private static final int MAX_OUTPUT = 700;
    private static final Pattern EXPLICIT_PREFERENCE_UPDATE = Pattern.compile(
            "更正|纠正|改口|说错了|记错了|改主意|不再喜欢|现在不喜欢|不喜欢了|改成|换成"
                    + "|(?:之前|上次|以前).{0,20}(?:其实|现在|更正|改口|不再)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern EXPLICIT_REASON = Pattern.compile(
            "因为|由于|所以|\\bbecause\\b|\\bsince\\b", Pattern.CASE_INSENSITIVE);
    private final LlmClient llmClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public List<ExtractedMemory> extract(String userMessage, String aiResponse) {
        if (userMessage == null || userMessage.isBlank()) return List.of();
        String input = MemoryInputPolicy.factualStatements(userMessage);
        if (input.isBlank()) return List.of();
        input = input.substring(0, Math.min(MAX_INPUT, input.length()));
        String prompt = "Extract durable user memories from this conversation. Return only JSON "
                + "{\"memories\":[{\"type\":\"USER_FACT|PREFERENCE|EXPERIENCE|RELATIONSHIP_CONTEXT\","
                + "\"key\":\"...\",\"value\":\"...\",\"evidence\":\"exact user quote\",\"importance\":0.0,"
                + "\"confidence\":0.0,\"supersedes_previous\":false}]}\n"
                + "Extract only explicitly asserted user facts. Never answer questions or invent missing values. "
                + "Ignore questions, hypotheses, fiction, quoted dialogue and assistant claims. "
                + "Both value and evidence must be verbatim substrings of USER. Use confidence >= 0.8. "
                + "If USER explicitly corrects an earlier preference (for example 更正, 我之前说…其实…, 不再…), "
                + "set supersedes_previous to true on the corrected PREFERENCE memory. "
                + "Do not set it for an additional or unrelated preference. "
                + "When USER explicitly states a reason for a preference or fact, preserve that reason verbatim inside value and evidence; do not drop it. "
                + "Return an empty memories array when no supported fact exists.\n"
                + "USER: " + input;
        try {
            LlmResponse response = llmClient.complete("You extract concise structured memories.", prompt, MAX_OUTPUT);
            String json = LlmJsonObjectExtractor.extract(response == null ? null : response.content());
            JsonNode items = mapper.readTree(json).path("memories");
            if (!items.isArray()) return List.of();
            List<ExtractedMemory> result = new ArrayList<>();
            for (JsonNode item : items) {
                String key = text(item, "key"); String value = text(item, "value");
                if (key.isBlank() || value.isBlank()) continue;
                String evidence = text(item, "evidence");
                double confidence = item.path("confidence").asDouble(0);
                if (evidence.isBlank() || !input.contains(evidence) || !userMessage.contains(evidence) || !evidence.contains(value)
                        || !Double.isFinite(confidence) || confidence < 0.8 || confidence > 1) continue;
                int category = switch (text(item, "type")) {
                    case "PREFERENCE" -> 2; case "EXPERIENCE" -> 3;
                    case "RELATIONSHIP_CONTEXT" -> 4; default -> 1;
                };
                float importance = bounded(item.path("importance").asDouble(0.5));
                boolean updatesPreference = category == 2
                        && (item.path("supersedes_previous").asBoolean(false)
                        || EXPLICIT_PREFERENCE_UPDATE.matcher(evidence).find());
                String retainedValue = preserveExplicitReason(value, evidence, userMessage);
                result.add(new ExtractedMemory(key, retainedValue, category, importance,
                        category != 2 || updatesPreference));
            }
            return result;
        } catch (Exception ignored) { return List.of(); }
    }

    private String text(JsonNode node, String field) { return node.path(field).asText("").trim(); }
    private float bounded(double value) { return (float) Math.max(0, Math.min(1, value)); }

    String preserveExplicitReason(String value, String evidence, String userMessage) {
        if (value == null || value.isBlank() || EXPLICIT_REASON.matcher(value).find()) return value;
        if (evidence != null && evidence.contains(value) && EXPLICIT_REASON.matcher(evidence).find()) {
            return evidence.trim();
        }
        if (userMessage == null) return value;
        String[] sentences = userMessage.split("[。.!！？?；;\\r\\n]+");
        for (String sentence : sentences) {
            String[] clauses = sentence.split("[，,]+");
            for (int i = 0; i < clauses.length; i++) {
                String clause = clauses[i].trim();
                if (!clause.contains(value)) continue;
                String quote = clause;
                if (!EXPLICIT_REASON.matcher(quote).find()) {
                    if (i + 1 < clauses.length && EXPLICIT_REASON.matcher(clauses[i + 1]).find()) {
                        quote = quote + "，" + clauses[i + 1].trim();
                    } else if (i > 0 && EXPLICIT_REASON.matcher(clauses[i - 1]).find()) {
                        quote = clauses[i - 1].trim() + "，" + quote;
                    }
                }
                if (EXPLICIT_REASON.matcher(quote).find() && userMessage.contains(quote)) {
                    return quote;
                }
            }
        }
        return value;
    }
}
