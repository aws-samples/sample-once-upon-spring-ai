# Once Upon Spring AI: A Developer's Epic Journey into Agentic Java

![Header Image](images/home.png)

_"Roll for Initiative... in Java!"_

# ---> [LINK TO THE AWS WORKSHOP](https://catalog.us-east-1.prod.workshops.aws/workshops/a49bf534-72f6-4571-bf77-ed201854284a)

Welcome, brave adventurer, to the ultimate Spring AI quest! This comprehensive workshop will transform you from a coding apprentice into a master of AI agent orchestration using **Java 25** and **Spring AI**. Through five epic chapters, you'll learn to create, equip, and command digital companions that can think, act, and collaborate like a legendary adventuring party.

## 🌐 The Complete Adventure Map

Your journey through the realms of AI agents is carefully structured as a progressive quest. **Each chapter builds upon the previous one** - complete them in order to unlock the full power of Spring AI!

### 🧙‍♂️ [Chapter 1: The Art of Agent Summoning](chapter1/)
**Master the fundamental ritual of agent creation**
- Learn what Spring AI is and how it works
- Summon your first AI companion — a Game Master chatbot
- Configure Amazon Bedrock models and system prompts
- Understand the core concepts of agent development

### ⚔️ [Chapter 2: AI Agent with Built-in Tools](chapter2/)
**Equip your agents with community-powered tools**
- Discover Spring AI community tools (`spring-ai-agent-utils`)
- Learn how agents autonomously choose and use tools
- Master web scraping and information gathering with `SmartWebFetchTool`
- Understand tool registration and the agentic loop

### 🔨 [Chapter 3: The Adventurer's Arsenal](chapter3/)
**Forge your own custom tools and enchantments**
- Transform Java methods into agent tools with `@Tool` and `@ToolParam`
- Create the legendary Dice of Destiny
- Master the `//SOURCES` directive for multi-file JBang projects
- Build domain-specific capabilities using Java 25 records

### 📜 [Chapter 4: The Chronicle - Session Memory](chapter4/)
**Give your Game Master a memory that survives long adventures**
- Remember the conversation with Spring AI 2.1 session memory (`SessionAdvisors`)
- Watch compaction trim what the model sees while the session log keeps every turn
- Let the model search what was trimmed with `SessionRecallTools`
- Reuse the same session memory in Chapters 5 and 6

### 🌐 [Chapter 5: The Tavern Notice Board - MCP Integration](chapter5/)
**Expose tools as remote services through Model Context Protocol**
- Build and deploy an MCP server with Spring Boot and `@McpTool`
- Create an MCP client with an interactive REPL
- Understand distributed tool architectures over Streamable HTTP
- Master external service connections using `SyncMcpToolCallbackProvider`

### 🏰 [Chapter 6: The Council of Agents - A2A Mastery](chapter6/)
**Command multiple agents in perfect harmony**
- Build a complete multi-agent TTRPG system with character inventory management
- Expose `ChatClientAgent`s over A2A with `AgentExecutorAdapter` and `ConvertingAgent`
- Call remote agents with `A2ARemoteAgent` and expose them to the model with `AgentTools`
- Orchestrate specialized agents (Rules, Character, Game Master) working together
- Reuse The Chronicle's session memory with `SessionFeature` in the orchestrator
- Combine A2A, MCP, and RAG in a single architecture

## 🗺️ Choose Your Path

Before you start, commit to **one** of the two paths below. Both are first-class — pick the one that fits how you want to work.

### 🧙 The JBang Path

**For:** Java developers curious to try a new way of running Java, and non-Java developers who want a minimal setup.

**Tooling:** JBang CLI + any text editor (VS Code, Sublime, nano — whatever you like).

**You'll run code like this:** `jbang GameMasterSimple.java`

**The contract:** Follow the workshop instructions exactly as written. If you deviate, you're on your own.

---

### ⚔️ The IntelliJ Path

**For:** Java developers who want to work the way they usually do.

**Tooling:** IntelliJ IDEA + Maven. **No JBang needed.**

**Prerequisite:** You already have **IntelliJ IDEA for Java** installed on your laptop (Community or Ultimate). This path does not cover installing the IDE.

**You'll run code like this:** open `chapter1-maven/` in IntelliJ, click the green arrow next to `main()` in `GameMasterSimple.java`.

**The contract:** Work the way you normally do. If your IntelliJ / Maven / JDK setup has quirks, you're on your own.

> ⚠️ **Pick one and stick to it.** Mixing paths (editing the JBang file while running the Maven project, or vice versa) is the fastest way to get confused.

## 🎒 Preparing for Your Quest

### Essential Gear (Prerequisites)

Before embarking on this legendary adventure, ensure you have:

1. **Java 25** (25.0.5.1 or later) as your trusty spellcasting focus.

> **Java version:** use Java 25.0.5.1 or later, the latest Java 25 release on November 20, 2026. It fixes [CVE-2026-114938](https://nvd.nist.gov/vuln/detail/cve-2026-114938), a bug in the JDK's Base64 decoder. If `java -version` shows an older 25 build, install the latest [Amazon Corretto 25](https://docs.aws.amazon.com/corretto/latest/corretto-25-ug/downloads-list.html) and open a new terminal.

#### 🧙 If you picked the JBang Path

**Install JBang**

[JBang](https://www.jbang.dev/) runs `.java` files directly with dependencies declared as `//DEPS` comments — no Maven, no Gradle, no `pom.xml`.

```bash
curl -Ls https://sh.jbang.dev | bash -s - app setup
jbang --version
```

**Install Java 25 via JBang**

```bash
jbang jdk install 25
jbang jdk default 25
eval $(jbang jdk java-env)
java -version   # Should show: openjdk version "25.0.5.1" (or later)
```

To make this permanent, add `eval $(jbang jdk java-env)` to your `~/.bashrc` or `~/.zshrc`.

#### ⚔️ If you picked the IntelliJ Path

**Install Java 25**

Install JDK 25.0.5.1 or later the way you normally do — [Amazon Corretto](https://docs.aws.amazon.com/corretto/latest/corretto-25-ug/downloads-list.html), Homebrew (`brew install openjdk@25`), or your usual JDK manager. Verify:

```bash
java -version   # Should show: openjdk version "25.0.5.1" (or later)
```

---

**Amazon Bedrock API Key** — this content uses **Amazon Bedrock** so make sure to get your API key to get started

   1. Sign in to the <a href="https://console.aws.amazon.com/bedrock" target="_blank">Amazon Bedrock Console</a>
   2. In the left navigation pane, select **API keys**
   3. Click the **Short-term API keys** tab, then choose **Generate short-term API key**
   4. Copy the generated API key and set it as an environment variable:

   ```bash
   export AWS_BEARER_TOKEN_BEDROCK=<your-api-key>
   ```

   > 💡 **Tip:** A plain `export` only lives in the current terminal. If you'd like every new shell, IDE
   > run-config, and tool to inherit it, add the line to `~/.zshenv` (zsh) or `~/.bash_profile` (bash)
   > instead. This avoids the classic *"why isn't my agent answering?"* surprise when you open a new
   > terminal mid-workshop.

**A sense of adventure** and willingness to experiment! 🎲

### ✅ Verify your setup

Before running Chapter 1, paste this into your terminal — it gives a one-glance health check.

```bash
java -version
echo "Bedrock:  ${AWS_BEARER_TOKEN_BEDROCK:+OK (length=${#AWS_BEARER_TOKEN_BEDROCK})}${AWS_BEARER_TOKEN_BEDROCK:-MISSING — see step 3}"
```
You should see `openjdk version "25.0.5.1"` (or later) line and `Bedrock: OK (length=NNNN)`.

If `Bedrock` says `MISSING`, revisit Amazon Bedrock API Key step above.

## 🎯 How to Embark on Your Quest

### The Sacred Order of Learning

**⚠️ REMINDER**: Complete the chapters in order! Each builds upon the previous one's knowledge and skills.

1. **Progress through each chapter** - Don't skip ahead, each chapter introduces essential concepts
2. **Complete all TODOs** - Each chapter has guided exercises to master the concepts
3. **Test your creations** - Run your agents with `jbang` and see them come to life
4. **Experiment and explore** - Try variations and push the boundaries

### Workshop Structure

Each chapter follows the same magical pattern:

- 📜 **README Guide**: Complete instructions and background lore
- 🎯 **TODO Exercises**: Hands-on coding challenges to complete
- 🧪 **Testing Instructions**: How to verify your magical creations work
- 🏆 **Solution Reference**: Complete working examples in the solution branch

## 🧙‍♂️ What is Spring AI?

Spring AI is a powerful framework for creating AI-powered applications in Java - think of it as your spellbook for summoning digital companions that can interact with tools and services. Like a well-equipped adventuring party, Spring AI provides:

- 🎭 **Agent Creation**: Easy summoning via `ChatClient` — the gateway to AI conversations
- ⚔️ **Tool Integration**: Built-in `@Tool` / `@ToolParam` annotations and community tools
- 🔄 **Model Flexibility**: Support for multiple AI providers (Amazon Bedrock, OpenAI, Ollama, and more)
- 🌐 **External Connections**: Integration with services through MCP (Model Context Protocol)
- 🏰 **Multi-Agent Systems**: Coordinate multiple agents using A2A (Agent-to-Agent) protocol

### 📖 The Sacred Terminology

- 🤖 **ChatClient**: The central abstraction for interacting with an AI model in Spring AI
- 🕵️ **Agent<I, O>**: The type-safe agent abstraction introduced by Spring AI Agent
- 🧩 **ChatClientAgent / A2ARemoteAgent**: Adapt a `ChatClient` into an agent, or call a remote A2A agent as one
- 🔧 **AgentTools**: Expose any agent as a tool the model can decide to call
- 🔁 **SessionFeature**: Keep an agent's conversation in a `SessionService`, with compaction
- 🔧 **@Tool**: Annotation that transforms a Java method into a callable AI function
- 📋 **System Prompt**: The character sheet defining your agent's personality and behavior
- 🧠 **ChatModel**: The bridge to the AI provider (Bedrock, OpenAI, etc.)
- 🌐 **MCP**: Model Context Protocol for connecting to external tool servers
- 🏰 **A2A**: Agent-to-Agent protocol for multi-agent communication
- 🎒 **JBang**: Build tool that runs `.java` files directly with embedded `//DEPS` metadata

## 🗂️ Project Structure

The repo ships **two parallel views of the same content** — pick the tree that matches your path.

### 🧙 JBang Path — single-file Java sources, run directly with `jbang`

```
sample-once-upon-spring-ai/
├── README.md
├── chapter1/                          # 🧙‍♂️ The Art of Agent Summoning
│   └── GameMasterSimple.java
├── chapter2/                          # ⚔️ AI Agent with Built-in Tools
│   └── GameMasterWithBuiltInTools.java
├── chapter3/                          # 🔨 The Adventurer's Arsenal
│   ├── DiceTools.java
│   └── GameMasterWithCustomTools.java
├── chapter4/                          # 📜 The Chronicle (session memory)
│   └── GameMasterChronicle.java
├── chapter5/                          # 🌐 The Tavern Notice Board (MCP)
│   ├── DiceRollMcpServer.java
│   ├── GameMasterMCPClient.java
│   └── application.properties
└── chapter6/                          # 🏰 The Council of Agents (A2A)
    ├── agents/
    │   ├── rules/
    │   │   ├── RulesAgent.java                 # Rules agent exposed over A2A with AgentExecutorAdapter
    │   │   └── RulesTools.java                 # PDF knowledge base search tools
    │   ├── character/
    │   │   ├── CharacterAgent.java             # Character agent exposed over A2A with AgentExecutorAdapter
    │   │   ├── CharacterTools.java             # Character CRUD & inventory tools
    │   │   └── characters.json                 # Persistent character storage
    │   └── gamemaster/
    │       ├── GameMasterOrchestrator.java     # Spring Boot app with ChatClientAgent + SessionFeature
    │       ├── GameMasterService.java          # A2A remote agents exposed as tools with AgentTools
    │       └── GameMasterController.java       # REST API endpoints
    ├── test/
    │   └── test.http                           # HTTP test requests
    └── utils/
        └── CreateKnowledgeBase.java            # PDF → vector store ingestion
```

### ⚔️ IntelliJ Path — Maven mirrors, open in IntelliJ and run from `main()`

```
sample-once-upon-spring-ai/
├── chapter1-maven/                    # Mirror of chapter1 — runs GameMasterSimple
├── chapter2-maven/                    # Mirror of chapter2 — runs GameMasterWithBuiltInTools
├── chapter3-maven/                    # Mirror of chapter3 — runs GameMasterWithCustomTools
├── chapter4-maven/                    # Mirror of chapter4 — runs GameMasterChronicle
├── chapter5-maven-server/             # MCP server (DiceRollMcpServer + application.properties)
├── chapter5-maven-client/             # MCP client (GameMasterMCPClient)
└── chapter6-maven/                    # Multi-module Maven project for the A2A council
    ├── rules/                         # → RulesAgent, RulesTools
    ├── character/                     # → CharacterAgent, CharacterTools, characters.json
    ├── gamemaster/                    # → GameMasterOrchestrator, Service, Controller
    └── utils/                         # → CreateKnowledgeBase
```

> 💡 Chapter 5 is split into **two** Maven projects (`-server` and `-client`) because MCP requires the server and client to run as independent processes — each gets its own `pom.xml` and IntelliJ run config. Chapter 6 is a single multi-module project so the four agents share dependencies and can be launched from one IntelliJ window.

## ☁️ Amazon Bedrock Models

You must have **permissions to Amazon Bedrock** in an AWS account. You can use any model available in your Bedrock console — update the model ID in each chapter's source file to match your preferred model.

This content default to:

- 🎭 **Anthropic Claude** (via Amazon Bedrock) — All chapters
- 🧮 **Amazon Titan Embed Text V2** — Chapter 6 (vector store embeddings)

## 🎓 Learning Objectives

By completing this workshop, you'll master:

- ✅ **Agent Fundamentals**: Create, configure, and deploy AI agents with Spring AI and `ChatClient`
- ✅ **Tool Mastery**: Use community tools and create custom ones with `@Tool`
- ✅ **External Integration**: Connect agents to external services via MCP
- ✅ **Multi-Agent Systems**: Build distributed applications with A2A protocol
- ✅ **Modern Java**: Leverage Java 25 features — records, unnamed classes, text blocks, `var`, and JBang

---

## 📚 Additional Resources — Continue Your Quest

This workshop is a **low-bar, practical intro**. Spring AI has many more abstractions than we
could cover in five chapters. If you want to go deeper, here's a curated path — grouped so you
can dive into whatever caught your interest.

### 🧙‍♂️ Spring AI — go beyond the intro

- 📖 **[Spring AI Reference Documentation](https://docs.spring.io/spring-ai/reference/)** — the complete guide
- 🤖 **[ChatClient API](https://docs.spring.io/spring-ai/reference/api/chatclient.html)** — fluent prompts, system prompts, entity mapping
- 🕵️ **[Spring AI Agent](https://github.com/spring-projects-experimental/spring-ai-agent)** — type-safe `Agent<I, O>`, `ChatClientAgent`, `AgentTools`, graph workflows and A2A integration (Chapter 6)
- 🧩 **[Advisors API](https://docs.spring.io/spring-ai/reference/api/advisors.html)** — the interceptor chain behind memory, RAG, and logging (Chapters 4 and 5 use `SessionAdvisors`; Chapter 6 uses `SessionFeature`)
- 🔧 **[Tool Calling](https://docs.spring.io/spring-ai/reference/api/tools.html)** — the full `@Tool` / `@ToolParam` model from Chapters 3–4
- 📚 **[Retrieval-Augmented Generation (RAG)](https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html)** — the patterns behind Chapter 6's rules agent
- 🗂️ **[Vector Stores](https://docs.spring.io/spring-ai/reference/api/vectordbs.html)** — swap the in-memory `SimpleVectorStore` for OpenSearch, pgvector, and more
- 🧠 **[Session Memory](https://docs.spring.io/spring-ai/reference/api/session.html)** — sessions, compaction and recall, the foundation for stateful agents (Chapter 4)
- 💻 **[Spring AI GitHub](https://github.com/spring-projects/spring-ai)** — source, issues, and release notes
- 🌱 **[Spring AI Community](https://github.com/spring-ai-community)** — `agent-utils` (Chapter 2) and the A2A bindings (Chapter 6) live here

### ☁️ Amazon Bedrock

- ☁️ **[Amazon Bedrock Documentation](https://docs.aws.amazon.com/bedrock/)** — model access and setup
- 🎭 **[Bedrock Converse API](https://docs.aws.amazon.com/bedrock/latest/userguide/conversation-inference.html)** — the unified inference API `BedrockProxyChatModel` calls under the hood
- 🔑 **[Bedrock API keys](https://docs.aws.amazon.com/bedrock/latest/userguide/api-keys.html)** — the short-term key you generated in setup
- 🧮 **[Titan Text Embeddings V2](https://docs.aws.amazon.com/bedrock/latest/userguide/titan-embedding-models.html)** — the embedding model powering Chapter 6's RAG

### 🌐 Protocols — MCP & A2A

- 🔌 **[Model Context Protocol](https://modelcontextprotocol.io/)** — the MCP spec (Chapter 5)
- 🔌 **[MCP Java SDK](https://java.sdk.modelcontextprotocol.io/)** — the `io.modelcontextprotocol` client/server library you used
- 🌐 **[A2A Protocol](https://a2a-protocol.org/latest/)** — Agent-to-Agent specification (Chapter 6)
- 🔧 **[Spring AI MCP](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-overview.html)** — how Spring AI wires MCP into the `ChatClient`

### 🎒 Tooling & Modern Java

- 📖 **[JBang Documentation](https://www.jbang.dev/documentation/jbang-all/latest/index.html)** — JBang user guide
- ☕ **[JEP 512: Compact Source Files & Instance Main Methods](https://openjdk.org/jeps/512)** — why `void main()` works without a class
- 🧱 **[Spring Modulith](https://spring.io/projects/spring-modulith)** — when your agent grows past a single file and you want clean module boundaries

### 🧭 Going to production

- 🏗️ **[AWS Agentic AI Patterns](https://docs.aws.amazon.com/prescriptive-guidance/latest/agentic-ai-patterns/agent-patterns.html)** — the pattern catalog (Tool-Based, RAG, Memory, Multi-Agent…) this workshop demonstrates
- 🏢 **[Amazon Bedrock AgentCore](https://aws.amazon.com/bedrock/agentcore/)** — managed runtime, memory, gateway, and identity for taking these agents to production

---

## 🎲 The Adventure Never Ends...

Remember, the most epic adventures are the ones you create yourself. Whether you're building the next great AI application or just exploring the boundaries of what's possible, you now have the tools and knowledge to make it happen.

_May your agents be wise, your tools be sharp, and your code compile on the first try!_ 🎲✨

---

**"The best way to predict the future is to build the agents that will create it."** - Modern Developer Wisdom

_Happy coding, Agent Master!_ 🐉⚔️🧙‍♂️
