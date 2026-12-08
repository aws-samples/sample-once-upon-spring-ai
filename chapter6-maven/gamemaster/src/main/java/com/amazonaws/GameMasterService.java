package com.amazonaws;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.a2aproject.sdk.A2A;
import org.a2aproject.sdk.spec.AgentCard;
import org.a2aproject.sdk.spec.TextPart;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.a2a.client.A2ARemoteAgent;
import org.springframework.ai.agent.tools.AgentTools;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/// Task delegated to a remote agent. The text is sent as an A2A TextPart.
record AgentTask(
        @com.fasterxml.jackson.annotation.JsonPropertyDescription(
                "The comprehensive task description and context to send to the agent")
        String task) {}

/// Discovers remote A2A agents and exposes each one as a Spring AI Agent.
/// The agents are also adapted into model-callable tools with AgentTools, so the
/// Game Master model can decide which specialist to delegate to.
@Service
class GameMasterService {

    private static final Logger log = LoggerFactory.getLogger(GameMasterService.class);

    private final Map<String, AgentCard> cards = new HashMap<>();
    private final Map<String, Agent<AgentTask, String>> agents = new HashMap<>();

    GameMasterService(@Value("${remote.agents.urls}") List<String> agentUrls) {
        for (var url : agentUrls) {
            try {
                log.info("Resolving agent card from: {}", url);
                var card = A2A.getAgentCard(url);
                var agent = A2ARemoteAgent.builder(card)
                        .inputConverter(AgentTask.class,
                                (input, _) -> List.of(new TextPart(((AgentTask) input).task())))
                        .outputType(String.class)
                        .timeout(Duration.ofSeconds(60))
                        .build();
                cards.put(card.name(), card);
                agents.put(card.name(), agent);
                log.info("Discovered agent: {} at {}", card.name(), url);
            } catch (Exception e) {
                log.error("Failed to connect to agent at {}: {}", url, e.getMessage());
            }
        }
    }

    /// Adapts every remote agent into a tool the Game Master model can call.
    List<ToolCallback> agentTools() {
        return agents.values().stream()
                .map(AgentTools::asToolCallback)
                .toList();
    }

    /// Sends a task to a specific remote agent. Used by the REST API, not by the model.
    String sendMessage(String agentName, String task) {
        log.info("Sending message to agent '{}': {}", agentName, task);

        var agent = agents.get(agentName);
        if (agent == null) {
            return "Agent '%s' not found. Available agents: %s"
                    .formatted(agentName, String.join(", ", agents.keySet()));
        }

        try {
            var result = agent.result(new AgentTask(task)).output();
            log.info("Agent '{}' response: {}", agentName, result);
            return result;
        } catch (Exception e) {
            log.error("Error sending message to agent '{}': {}", agentName, e.getMessage());
            return "Error communicating with agent '%s': %s".formatted(agentName, e.getMessage());
        }
    }

    /// Builds rich agent descriptions from A2A agent cards, including skills
    /// discovered via A2A.getAgentCard(). This gives the LLM full visibility into
    /// what each remote agent can do.
    String getAgentDescriptions() {
        return cards.values().stream()
                .map(card -> {
                    var sb = new StringBuilder();
                    sb.append("Agent: %s\n".formatted(card.name()));
                    sb.append("  Description: %s\n".formatted(
                            card.description() != null ? card.description() : "No description"));
                    if (card.skills() != null && !card.skills().isEmpty()) {
                        sb.append("  Skills:\n");
                        for (var skill : card.skills()) {
                            sb.append("    - %s: %s\n".formatted(skill.name(), skill.description()));
                            if (skill.examples() != null && !skill.examples().isEmpty()) {
                                sb.append("      Examples: %s\n".formatted(
                                        String.join(", ", skill.examples())));
                            }
                        }
                    }
                    return sb.toString();
                })
                .collect(Collectors.joining("\n"));
    }

    List<String> getAgentNames() {
        return List.copyOf(agents.keySet());
    }
}
