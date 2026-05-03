package com.hify.modules.workflow.engine;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor(staticName = "of")
public class NodeResult {
    private String nextNodeId; // null = use default edge
    private String condition;  // "true"/"false" for branches
}
