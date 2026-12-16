///usr/bin/env jbang "$0" "$@" ; exit $?

//JAVA 25+
//SOURCES CharacterTools.java
//REPOS mavencentral
//DEPS io.netty:netty-bom:4.2.22.Final@pom
//DEPS tools.jackson:jackson-bom:3.1.8@pom
//DEPS org.springframework.boot:spring-boot-dependencies:4.2.0@pom
//DEPS com.fasterxml.jackson.core:jackson-annotations:2.23
//DEPS org.springframework.boot:spring-boot-starter-web:4.2.0
//DEPS org.springframework.ai:spring-ai-bedrock-converse:2.1.0
//DEPS org.springframework.ai:spring-ai-client-chat:2.1.0
//DEPS org.springaicommunity:spring-ai-a2a-server-autoconfigure:0.4.0
//DEPS org.springframework.experimental.ai:spring-ai-agent:0.8.0
//DEPS org.springframework.experimental.ai:spring-ai-agent-a2a-server:0.8.0
//DEPS software.amazon.awssdk:bedrockruntime:2.60.1
//DEPS software.amazon.awssdk:auth:2.60.1
//DEPS org.apache.httpcomponents.client5:httpclient5:5.6.5
//DEPS org.apache.httpcomponents.core5:httpcore5:5.4.4
//DEPS org.apache.httpcomponents.core5:httpcore5-h2:5.4.4
//DEPS org.slf4j:slf4j-api:2.0.17
//RUNTIME_OPTIONS -Daws.region=us-west-2 --enable-native-access=ALL-UNNAMED

package com.amazonaws;

import org.a2aproject.sdk.server.agentexecution.AgentExecutor;
import org.a2aproject.sdk.spec.AgentCapabilities;
import org.a2aproject.sdk.spec.AgentCard;
import org.a2aproject.sdk.spec.AgentInterface;
import org.a2aproject.sdk.spec.AgentSkill;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.a2a.server.AgentExecutorAdapter;
import org.springframework.ai.agent.a2a.server.ConvertingAgent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.bedrock.converse.BedrockChatOptions;
import org.springframework.ai.bedrock.converse.BedrockProxyChatModel;
import org.springframework.ai.chat.client.ChatClient;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Value;

import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;

import java.util.List;
import java.util.Map;

/// Character Agent — TTRPG character management via A2A protocol.
/// Uses Spring AI A2A server autoconfiguration for agent discovery and communication.
/// Run with: jbang CharacterAgent.java
@SpringBootApplication
public class CharacterAgent {

    private static final String SYSTEM_PROMPT = """
        You are a TTRPG character management specialist. You handle character creation, lookup, and inventory.
        When creating characters, always roll ability scores using the traditional method: roll 4d6 and drop
        the lowest die for each of the six abilities (Strength, Dexterity, Constitution, Intelligence, Wisdom, Charisma).
        Use the appropriate tools to create, find, or list characters as requested.
        When finding a character, always include their full stats, level, XP, AND inventory in the response.
        For inventory management, use addInventoryItem and removeInventoryItem to track equipment, loot, and gold.
        Keep responses focused and always include ALL character details: class, race, stats, and inventory.
        """;

    public static void main(final String[] args) {
        // Step 1: Configure Spring Boot properties for this A2A agent server.
        System.setProperty("server.port", "8001");
        System.setProperty("server.servlet.context-path", "/a2a");
        System.setProperty("spring.application.name", "character-agent");
        System.setProperty("spring.ai.a2a.server.enabled", "true");
        // A2A SDK 1.4 rejects every request unless a TaskAuthorizationProvider is configured.
        // This local workshop turns that check off; see the warning in the workshop instructions.
        System.setProperty("a2a.authorization.required", "false");
        SpringApplication.run(CharacterAgent.class, args);
    }

    // Step 2: Publish an AgentCard so the orchestrator can discover what this agent can do.
    @Bean
    AgentCard agentCard(@Value("${server.port:8001}") int port,
                        @Value("${server.servlet.context-path:/a2a}") String contextPath) {
        return AgentCard.builder()
                .name("character_agent")
                .description("""
                    Specialized TTRPG character management agent that handles character creation, storage, and retrieval.
                    Creates new characters with proper ability score generation (4d6 drop lowest), manages character data
                    in persistent storage, and provides character lookup services. Maintains complete character profiles
                    including stats, inventory, and progression data for TTRPG campaigns.""")
                .supportedInterfaces(List.of(new AgentInterface("JSONRPC", "http://localhost:" + port + contextPath + "/")))
                .version("1.0.0")
                .capabilities(AgentCapabilities.builder().streaming(false).build())
                .defaultInputModes(List.of("text"))
                .defaultOutputModes(List.of("text"))
                .skills(List.of(
                    AgentSkill.builder()
                        .id("create_character").name("Create Character")
                        .description("Create a new TTRPG character with rolled ability scores")
                        .tags(List.of("character", "creation", "ttrpg"))
                        .examples(List.of("Create a female Elf Wizard named Lyria"))
                        .build(),
                    AgentSkill.builder()
                        .id("find_character").name("Find Character")
                        .description("Find an existing character by name — returns full stats, level, XP, and inventory")
                        .tags(List.of("character", "lookup", "inventory"))
                        .examples(List.of("Find the character named Ragnar"))
                        .build(),
                    AgentSkill.builder()
                        .id("list_characters").name("List Characters")
                        .description("List all characters in the database with their inventory")
                        .tags(List.of("character", "list"))
                        .examples(List.of("List all characters"))
                        .build(),
                    AgentSkill.builder()
                        .id("add_inventory").name("Add Inventory Item")
                        .description("Add an item to a character's inventory — use for loot, purchases, or quest rewards")
                        .tags(List.of("character", "inventory", "loot"))
                        .examples(List.of("Add a Longsword to Ragnar's inventory", "Give Lyria 50 gold pieces"))
                        .build(),
                    AgentSkill.builder()
                        .id("remove_inventory").name("Remove Inventory Item")
                        .description("Remove an item from a character's inventory — use when items are consumed, sold, or lost")
                        .tags(List.of("character", "inventory"))
                        .examples(List.of("Remove a health potion from Ragnar's inventory"))
                        .build()))
                .build();
    }

    // Step 3: Wire a ChatClient + CharacterTools into a ChatClientAgent served over A2A — that's how A2A invokes us.
    @Bean
    AgentExecutor agentExecutor(BedrockProxyChatModel chatModel, CharacterTools characterTools) {
        var chatClient = ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(characterTools)
                .build();

        Agent<String, String> agent = ChatClientAgent.builder(chatClient).build();
        return new AgentExecutorAdapter(ConvertingAgent.builder(agent).build());
    }
}

/// Bedrock ChatModel configuration
@Configuration
class CharacterAgentConfig {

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

/// Health check endpoint
@RestController
class CharacterAgentController {

    @GetMapping("/health")
    Map<String, String> health() {
        return Map.of("status", "healthy", "agent", "character-agent");
    }
}
