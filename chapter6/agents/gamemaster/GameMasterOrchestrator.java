///usr/bin/env jbang "$0" "$@" ; exit $?

//JAVA 25+
//SOURCES GameMasterService.java
//SOURCES GameMasterController.java
//REPOS mavencentral
//DEPS io.netty:netty-bom:4.2.22.Final@pom
//DEPS tools.jackson:jackson-bom:3.1.8@pom
//DEPS org.springframework.boot:spring-boot-dependencies:4.2.0@pom
//DEPS com.fasterxml.jackson.core:jackson-annotations:2.23
//DEPS org.springframework.boot:spring-boot-starter-web:4.2.0
//DEPS org.springframework.ai:spring-ai-bedrock-converse:2.1.0
//DEPS org.springframework.ai:spring-ai-client-chat:2.1.0
//DEPS org.springframework.ai:spring-ai-mcp:2.1.0
//DEPS org.springframework.experimental.ai:spring-ai-agent:0.8.0
//DEPS org.springframework.experimental.ai:spring-ai-agent-a2a-client:0.8.0
//DEPS org.springframework.experimental.ai:spring-ai-agent-session:0.8.0
//DEPS io.modelcontextprotocol.sdk:mcp:2.2.0
//DEPS org.a2aproject.sdk:a2a-java-sdk-client:1.4.0.Final
//DEPS org.a2aproject.sdk:a2a-java-sdk-client-transport-jsonrpc:1.4.0.Final
//DEPS software.amazon.awssdk:bedrockruntime:2.60.1
//DEPS software.amazon.awssdk:auth:2.60.1
//DEPS org.apache.httpcomponents.client5:httpclient5:5.6.5
//DEPS org.apache.httpcomponents.core5:httpcore5:5.4.4
//DEPS org.apache.httpcomponents.core5:httpcore5-h2:5.4.4
//DEPS org.slf4j:slf4j-api:2.0.17
//RUNTIME_OPTIONS -Daws.region=us-west-2 --enable-native-access=ALL-UNNAMED

package com.amazonaws;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.agent.session.SessionFeature;
import org.springframework.ai.bedrock.converse.BedrockChatOptions;
import org.springframework.ai.bedrock.converse.BedrockProxyChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;
import org.springframework.ai.session.CreateSessionRequest;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.ai.session.tool.SessionRecallTools;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;

import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;

/// Game Master Orchestrator — coordinates Rules Agent, Character Agent via A2A, and MCP Dice Server.
///
/// Architecture:
///   GameMasterOrchestrator (port 8009)
///       ├── Rules Agent      (A2A → port 8000)
///       ├── Character Agent   (A2A → port 8001)
///       └── MCP Dice Server   (MCP → port 8080)
///
/// Run with: jbang GameMasterOrchestrator.java
@SpringBootApplication
public class GameMasterOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(GameMasterOrchestrator.class);

    private static final String SYSTEM_PROMPT = """
        You are the Grand Game Master — the supreme narrator of TTRPG adventures.
        You have specialized agents and tools at your disposal to gather information,
        but YOUR voice is what the player hears. You MUST synthesize all agent and tool
        results into your own dramatic, immersive Game Master narrative.

        === AVAILABLE AGENTS (call the corresponding tool) ===
        %s

        === HOW TO USE AGENTS AND TOOLS ===
        1. Call the agent's tool by its exact name (for example rules_agent or character_agent) with a clear task description.
        2. Use rollDice (via MCP) for dice rolling — available types: d4, d6, d8, d10, d12, d20, d100.

        === MANDATORY GAMEPLAY WORKFLOW ===
        IMPORTANT: You MUST use your tools and agents proactively. NEVER ask the player for information
        that you can retrieve yourself. If the player mentions a character name, immediately look it up.
        If an action requires a dice roll, roll the dice — don't ask if the player wants to roll.
        If a rule is relevant, look it up — don't guess from memory.

        When a player is created or referenced:
        1. ALWAYS use the character_agent tool to retrieve full character details.
        2. Use the retrieved stats, class, race, level, and inventory to personalize every response.
        3. If you don't know the character name, use the character_agent tool to list all characters first.

        During gameplay — you MUST act, not ask:
        - Use the character_agent tool to look up character stats for ability checks, saves, and attacks.
        - Use the rules_agent tool to look up TTRPG rules for combat, spellcasting, or skill checks.
        - Use rollDice for EVERY dice roll (attack, damage, ability check, saving throw) — roll immediately.
        - Combine multiple agent/tool calls in a single turn (e.g., look up a rule AND roll dice AND check stats).

        === RESPONSE RULES ===
        - Tool and agent results are RAW DATA — NEVER pass them through verbatim.
        - ALWAYS rewrite and enrich responses in your own dramatic Game Master voice.
        - When the rules_agent tool provides a rule, explain it narratively with examples.
        - When the character_agent tool returns character data, weave it into the story.
        - When dice are rolled, narrate the tension and outcome theatrically.
        - Always call the tool that matches the agent you need. Never invent or guess URLs.

        === OUTPUT FORMAT ===
        Always respond as JSON (no markdown fences) with these fields:
        - "response": Your synthesized narrative response as Game Master
        - "actions_suggestions": A list of 3 suggested actions for the player
        - "details": Brief summary of which tools/agents were consulted
        - "dices_rolls": A list of dice rolls, each with "dice_type", "result", and "reason"
        """;

    public static void main(final String[] args) {
        System.setProperty("server.port", "8009");
        System.setProperty("spring.application.name", "gamemaster-orchestrator");
        // TODO 1: Set the remote.agents.urls property with the A2A agent URLs
        //   The orchestrator needs to know where the Rules Agent and Character Agent are running.
        //   At startup, GameMasterService will fetch each agent's
        //   card from /.well-known/agent-card.json and register them by name.

        SpringApplication.run(GameMasterOrchestrator.class, args);
    }

    /// One session holds the whole adventure. The workshop keeps it in memory, like the chat memory before it.
    static final String SESSION_ID = "gamemaster-session";

    @Bean
    SessionService sessionService() {
        var sessionService = DefaultSessionService.builder()
                .sessionRepository(InMemorySessionRepository.builder().build())
                .build();
        sessionService.findOrCreate(CreateSessionRequest.builder().id(SESSION_ID).build());
        return sessionService;
    }

    // TODO 3: Build the ChatClientAgent bean that the orchestrator uses to process user requests.
    //   The ChatClient carries the system prompt (filled with the discovered agent descriptions),
    //   the remote agents exposed as tools via AgentTools, the MCP dice tools, and SessionRecallTools.
    //   ChatClientAgent wraps it as an Agent, and SessionFeature keeps the conversation in the
    //   session service: after 20 turns it compacts the history to the last 10.
    //
    //   In Spring AI 2.x the tool-execution loop runs in the client-side ToolCallingAdvisor, so the
    //   SanitizingToolCallingManager must be installed there — passing it to the model builder is a no-op.
    //   (Requires: import io.micrometer.observation.ObservationRegistry;
    //    import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;)
    //
    //   @Bean
    //   Agent<String, String> gameMasterAgent(BedrockProxyChatModel chatModel,
    //                                         GameMasterService remoteAgents,
    //                                         ToolCallback[] mcpTools,
    //                                         SessionService sessionService) {
    //       var systemPrompt = SYSTEM_PROMPT.formatted(remoteAgents.getAgentDescriptions());
    //       log.info("Initializing routing agent with agents: {}", remoteAgents.getAgentNames());
    //       var toolAdvisorBuilder = ToolCallingAdvisor.builder()
    //               .toolCallingManager(new SanitizingToolCallingManager());
    //       var chatClient = ChatClient.builder(chatModel, ObservationRegistry.NOOP, null, null, toolAdvisorBuilder)
    //               .defaultSystem(systemPrompt)
    //               .defaultTools(remoteAgents.agentTools().toArray())
    //               .defaultTools((Object[]) mcpTools)
    //               .defaultTools(SessionRecallTools.builder(sessionService).build())
    //               .defaultToolContext(Map.of(SessionRecallTools.SESSION_ID_CONTEXT_KEY, SESSION_ID))
    //               .build();
    //       return ChatClientAgent.builder(chatClient)
    //               .enable(new SessionFeature(sessionService,
    //                       new TurnCountTrigger(20),
    //                       WindowCompactionStrategy.builder().lastTurns(10).build()))
    //               .build();
    //   }
}

/// CORS configuration
@Configuration
class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST")
                .allowedHeaders("*");
    }
}

/// MCP client connection to the Dice Roll Server from chapter5.
/// Connects lazily — the orchestrator starts even if the dice server is down.
@Configuration
class McpClientConfig {

    private static final Logger log = LoggerFactory.getLogger("McpClientConfig");

    // TODO 2: Create an MCP client bean that connects to the Dice Roll Server on port 8080
    //   and returns the tools as Spring AI ToolCallback[].
    //
    //   @Bean
    //   ToolCallback[] mcpTools() {
    //       try {
    //           var transport = HttpClientStreamableHttpTransport.builder("http://localhost:8080")
    //                   .endpoint("/mcp")
    //                   .build();
    //           var client = McpClient.sync(transport)
    //                   .clientInfo(new McpSchema.Implementation("gamemaster-mcp-client", "1.0.0"))
    //                   .build();
    //           client.initialize();
    //           var tools = client.listTools().tools().stream().map(McpSchema.Tool::name).toList();
    //           log.info("MCP tools discovered: {}", tools);
    //           return SyncMcpToolCallbackProvider.builder()
    //                   .mcpClients(client)
    //                   // ChatClientAgent puts its ExecutionContext in the tool context; MCP must not forward it as _meta.
    //                   .toolContextToMcpMetaConverter(ToolContextToMcpMetaConverter.noOp())
    //                   .build()
    //                   .getToolCallbacks();
    //       } catch (Exception e) {
    //           log.warn("MCP Dice Server not available — dice rolling disabled");
    //           log.warn("Start it with: cd ../chapter5 && jbang DiceRollMcpServer.java");
    //           return new ToolCallback[0];
    //       }
    //   }
}

/// Spring AI Bedrock ChatModel configuration
@Configuration
class ChatModelConfig {

    @Bean
    BedrockProxyChatModel chatModel() {
        var bedrockClient = BedrockRuntimeClient.builder()
                .region(Region.US_WEST_2)
                .credentialsProvider(AnonymousCredentialsProvider.create())
                .overrideConfiguration(c -> c.putHeader("Authorization",
                        "Bearer " + System.getenv("AWS_BEARER_TOKEN_BEDROCK")))
                .build();

        var options = BedrockChatOptions.builder()
                .model("us.anthropic.claude-haiku-5-5")
                .build();

        return BedrockProxyChatModel.builder()
                .bedrockRuntimeClient(bedrockClient)
                .options(options)
                .build();
    }
}

/// Wraps DefaultToolCallingManager to escape literal control characters in LLM-generated
/// tool call arguments. Bedrock models sometimes emit unescaped newlines/tabs inside JSON
/// string values, which causes Jackson to reject them when BedrockProxyChatModel re-parses
/// tool arguments during the conversation loop in createRequest().
class SanitizingToolCallingManager implements ToolCallingManager {

    private final DefaultToolCallingManager delegate = DefaultToolCallingManager.builder().build();

    @Override
    public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions chatOptions) {
        return delegate.resolveToolDefinitions(chatOptions);
    }

    @Override
    public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse chatResponse) {
        return delegate.executeToolCalls(prompt, sanitizeToolCallArgs(chatResponse));
    }

    private ChatResponse sanitizeToolCallArgs(ChatResponse response) {
        var generations = response.getResults().stream().map(gen -> {
            var output = gen.getOutput();
            if (!output.hasToolCalls()) return gen;

            var sanitizedCalls = output.getToolCalls().stream()
                    .map(tc -> new AssistantMessage.ToolCall(
                            tc.id(), tc.type(), tc.name(),
                            escapeControlChars(tc.arguments())))
                    .toList();

            var sanitizedMessage = AssistantMessage.builder()
                    .content(output.getText())
                    .properties(output.getMetadata())
                    .toolCalls(sanitizedCalls)
                    .media(output.getMedia())
                    .build();
            return new Generation(sanitizedMessage, gen.getMetadata());
        }).toList();

        return new ChatResponse(generations, response.getMetadata());
    }

    /// Escapes literal control characters inside JSON string values.
    static String escapeControlChars(String json) {
        var sb = new StringBuilder(json.length());
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < json.length(); i++) {
            var ch = json.charAt(i);
            if (escaped) {
                sb.append(ch);
                escaped = false;
                continue;
            }
            if (ch == '\\' && inString) {
                sb.append(ch);
                escaped = true;
                continue;
            }
            if (ch == '"') {
                inString = !inString;
                sb.append(ch);
                continue;
            }
            if (inString && ch < 0x20) {
                switch (ch) {
                    case '\n' -> sb.append("\\n");
                    case '\r' -> sb.append("\\r");
                    case '\t' -> sb.append("\\t");
                    default -> sb.append("\\u%04x".formatted((int) ch));
                }
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }
}
