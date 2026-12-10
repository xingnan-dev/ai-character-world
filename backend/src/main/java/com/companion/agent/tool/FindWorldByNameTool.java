package com.companion.agent.tool;

import com.companion.agent.AgentResourceLookupService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class FindWorldByNameTool implements AgentTool {

    private final AgentResourceLookupService lookup;
    private final ObjectMapper mapper;

    public FindWorldByNameTool(AgentResourceLookupService lookup, ObjectMapper mapper) {
        this.lookup = lookup;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "find_world_by_name";
    }

    @Override
    public String description() {
        return "Find worlds owned by the current user by name. Returns EXACT_MATCH only when "
                + "exactly one world matches; otherwise returns bounded AMBIGUOUS or "
                + "PARTIAL_MATCH candidates, or NOT_FOUND. Read-only; creates nothing.";
    }

    @Override
    public String inputSchema() {
        return "{name: string, 1-100 characters}";
    }

    @Override
    public void validate(JsonNode arguments) {
        ToolArguments.exact(arguments, "name");
        ToolArguments.text(arguments, "name", 100);
    }

    @Override
    public String execute(Long userId, JsonNode arguments) {
        validate(arguments);
        AgentResourceLookupService.LookupResult result =
                lookup.findWorlds(userId, ToolArguments.text(arguments, "name", 100));
        return json(result);
    }

    private String json(Object value) {
        try {
            String output = mapper.writeValueAsString(value);
            return output.length() > 5000 ? output.substring(0, 5000) : output;
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
    }
}
