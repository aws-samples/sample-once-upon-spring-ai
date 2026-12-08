///usr/bin/env jbang "$0" "$@" ; exit $?

//JAVA 25+
//SOURCES RulesTools.java
//FILES gm_knowledge_base.json=./../../utils/gm_knowledge_base.json
//REPOS mavencentral
//DEPS io.netty:netty-bom:4.2.22.Final@pom
//DEPS tools.jackson:jackson-bom:3.1.8@pom
//DEPS org.springframework.boot:spring-boot-dependencies:4.2.0@pom
//DEPS com.fasterxml.jackson.core:jackson-annotations:2.23
//DEPS org.springframework.boot:spring-boot-starter-web:4.2.0
//DEPS org.springframework.ai:spring-ai-bedrock-converse:2.1.0
//DEPS org.springframework.ai:spring-ai-client-chat:2.1.0
//DEPS org.springframework.ai:spring-ai-vector-store:2.1.0
//DEPS org.springframework.ai:spring-ai-bedrock:2.1.0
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
import io.micrometer.observation.ObservationRegistry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.a2a.server.AgentExecutorAdapter;
import org.springframework.ai.agent.a2a.server.ConvertingAgent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.bedrock.converse.BedrockChatOptions;
import org.springframework.ai.bedrock.converse.BedrockProxyChatModel;
import org.springframework.ai.bedrock.titan.BedrockTitanEmbeddingModel;
import org.springframework.ai.bedrock.titan.api.TitanEmbeddingBedrockApi;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.annotation.Value;

import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/// Rules Agent — TTRPG 5e rules lookup via A2A protocol with vector knowledge base.
/// Prerequisites: Run utils/CreateKnowledgeBase.java first to generate the knowledge base.
/// Run with: jbang RulesAgent.java
@SpringBootApplication
public class RulesAgent {

    private static final String SYSTEM_PROMPT = """
        You are a TTRPG 5e rules expert. When asked about rules, ALWAYS use the queryRules tool
        to find the relevant rule from the official source — never answer from memory alone.
        Provide a clear, concise answer that includes:
        1. The rule mechanic (what dice to roll, what modifiers apply, DCs, etc.)
        2. The page reference from the source material
        3. Any relevant conditions, advantages, or disadvantages
        Keep responses focused, actionable, and ready for the Game Master to use in gameplay.
        """;

    public static void main(final String[] args) {
        // TODO 1: Configure Spring Boot properties for this A2A agent server.
        //   Use System.setProperty() to set five properties before SpringApplication.run():
        //     - Server port (this agent runs on port 8000)
        //     - Servlet context path (A2A convention uses "/a2a")
        //     - Application name
        //     - Enable the A2A server auto-configuration
        //     - "a2a.authorization.required" → "false" (A2A SDK 1.4 rejects every request without a
        //       TaskAuthorizationProvider; this local workshop turns that check off)

        SpringApplication.run(RulesAgent.class, args);
    }

    // TODO 2: Create an AgentCard bean that describes this agent to the A2A network.
    //   The AgentCard is published at /.well-known/agent-card.json so other agents can discover you.
    //   Use AgentCard.builder() to set: name, description, supportedInterfaces (one JSONRPC AgentInterface
    //   with the agent URL), version, capabilities, I/O modes, and skills.
    //   A good description is "TTRPG 5e rules expert. Use to look up combat, spellcasting and skill rules with page references."
    //   Inject the port and context path via @Value to construct the URL dynamically.
    //   Define at least one AgentSkill for rules lookup with an id, name, description, tags, and examples.
    //   Use a tool-safe agent name such as "rules_agent" — the Game Master exposes this
    //   agent as a tool, and tool names must match [a-zA-Z0-9_-]+.

    // TODO 3: Create an AgentExecutor bean that runs a ChatClientAgent with the RulesTools.
    //   ChatClientAgent exposes the ChatClient as an Agent<String, String>. ConvertingAgent
    //   adapts it to the A2A parts/artifacts types, and AgentExecutorAdapter serves it over A2A.
    //
    //   @Bean
    //   AgentExecutor agentExecutor(BedrockProxyChatModel chatModel, RulesTools rulesTools) {
    //       var chatClient = ChatClient.builder(chatModel)
    //               .defaultSystem(SYSTEM_PROMPT)
    //               .defaultTools(rulesTools)
    //               .build();
    //       Agent<String, String> agent = ChatClientAgent.builder(chatClient).build();
    //       return new AgentExecutorAdapter(ConvertingAgent.builder(agent).build());
    //   }
}

/// Vector store configuration — loads the knowledge base from classpath
@Configuration
class VectorStoreConfig {

    private static final Logger log = LoggerFactory.getLogger("VectorStoreConfig");
    private static final String VECTOR_STORE_RESOURCE = "gm_knowledge_base.json";

    @Bean
    BedrockTitanEmbeddingModel embeddingModel() {
        var titanApi = new TitanEmbeddingBedrockApi(
                "amazon.titan-embed-text-v2:0",
                "us-west-2",
                Duration.ofSeconds(60));
        return new BedrockTitanEmbeddingModel(titanApi, ObservationRegistry.NOOP);
    }

    @Bean
    VectorStore vectorStore(BedrockTitanEmbeddingModel embeddingModel) throws IOException {
        var store = SimpleVectorStore.builder(embeddingModel).build();

        var resource = new ClassPathResource(VECTOR_STORE_RESOURCE);
        if (resource.exists()) {
            store.load(resource);
            log.info("Loaded knowledge base from classpath: {} ({} bytes)",
                    VECTOR_STORE_RESOURCE, resource.contentLength());
        } else {
            log.warn("Knowledge base not found on classpath: {}. Run CreateKnowledgeBase.java first!",
                    VECTOR_STORE_RESOURCE);
        }

        return store;
    }
}

/// Bedrock ChatModel configuration
@Configuration
class RulesAgentConfig {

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
