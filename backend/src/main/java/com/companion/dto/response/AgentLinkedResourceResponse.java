package com.companion.dto.response;

import lombok.Data;

/**
 * Persisted association shown in run history. Name is a server-side snapshot; older runs have none.
 */
@Data
public class AgentLinkedResourceResponse {
    private String type;
    private Long id;
    private String name;
}
