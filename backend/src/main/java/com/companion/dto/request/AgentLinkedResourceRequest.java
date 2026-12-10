package com.companion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * Structured, optional identity of an owned world or character selected in the product UI.
 * The backend revalidates ownership, type and availability; no display name is trusted from the client.
 */
@Data
public class AgentLinkedResourceRequest {

    @NotBlank
    @Pattern(regexp = "WORLD|CHARACTER", message = "linkedResource.type must be WORLD or CHARACTER")
    private String type;

    @NotNull
    @Positive
    private Long id;
}
