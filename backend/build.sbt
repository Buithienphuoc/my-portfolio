// =============================================================================================
// Portfolio backend – Play Framework 3 + Scala 3, organized as Hexagonal Architecture.
//
//                        ┌──────────────────────────────┐
//   Angular  ──HTTP──►   │  bootstrap (Play app)         │  routes, composition root, seeding,
//                        │  wires adapters to ports      │  knowledge-source adapters
//                        └──────────────┬───────────────┘
//            ┌──────────┬──────────┬────┴─────┬──────────┬──────────┬──────────┬──────────┐
//            ▼          ▼          ▼          ▼          ▼          ▼          ▼          ▼
//          media     profile     page      project     post     mailbox    hobby     chatbot
//            │  each module: domain ◄ application (ports + services) ◄ adapters (Postgres, HTTP)
//            └──────────┴──────────┴────┬─────┴──────────┴──────────┴──────────┘
//                                       ▼
//                        platform (Db, Flyway, JSON/HTTP helpers)  ──►  core (shared kernel)
//
// Modules never depend on each other. The chatbot learns about the other modules only through
// its own `KnowledgeSource` port, which bootstrap implements with each module's query services.
// =============================================================================================

ThisBuild / scalaVersion := "3.3.6"
ThisBuild / organization := "dev.phuocbui.portfolio"
ThisBuild / version      := "1.0.0"
ThisBuild / csrConfiguration := csrConfiguration.value.withParallelDownloads(2)
ThisBuild / scalacOptions ++= Seq("-Wunused:imports", "-Wconf:src=.*routes.*:s")

val playVersion = play.core.PlayVersion.current
val jackson     = "2.19.1"
val langchain4j = "1.25.0"
val langgraph4j = "1.9.13"
val munit       = "org.scalameta" %% "munit" % "1.1.1" % Test

// Flyway brings a newer Jackson than Play/Pekko; align every Jackson module on one version.
val jacksonOverrides = Seq(
  "com.fasterxml.jackson.core"       % "jackson-databind"               % jackson,
  "com.fasterxml.jackson.core"       % "jackson-core"                   % jackson,
  "com.fasterxml.jackson.core"       % "jackson-annotations"            % jackson,
  "com.fasterxml.jackson.dataformat" % "jackson-dataformat-cbor"        % jackson,
  "com.fasterxml.jackson.datatype"   % "jackson-datatype-jdk8"          % jackson,
  "com.fasterxml.jackson.datatype"   % "jackson-datatype-jsr310"        % jackson,
  "com.fasterxml.jackson.module"     % "jackson-module-parameter-names" % jackson,
  "com.fasterxml.jackson.module"    %% "jackson-module-scala"           % jackson
)

val common = Seq(
  dependencyOverrides ++= jacksonOverrides,
  libraryDependencies += munit,
  Compile / doc / sources := Seq.empty,
  Compile / packageDoc / publishArtifact := false
)

/** Shared kernel: value types, validation and errors used by every module. No libraries. */
lazy val core = (Project("core", file("core")))
  .settings(common)

/** Technical platform shared by the adapters: PostgreSQL pool, Flyway, Play JSON/HTTP helpers. */
lazy val platform = (Project("platform", file("platform")))
  .dependsOn(core)
  .settings(common, libraryDependencies ++= Seq(
    "org.playframework"        %% "play"                       % playVersion,
    "org.playframework.anorm"  %% "anorm"                      % "2.7.0",
    "com.zaxxer"                % "HikariCP"                   % "6.3.0",
    "org.postgresql"            % "postgresql"                 % "42.7.7",
    "org.flywaydb"              % "flyway-core"                % "11.20.3",
    "org.flywaydb"              % "flyway-database-postgresql" % "11.20.3"
  ))

def domainModule(name: String): Project =
  Project(name, file(s"modules/$name"))
    .dependsOn(core, platform)
    .settings(common)

lazy val media   = domainModule("media")
lazy val profile = domainModule("profile")
lazy val page    = domainModule("page")
lazy val projects = domainModule("projects")
lazy val post    = domainModule("post")
lazy val mailbox = domainModule("mailbox")
lazy val hobby   = domainModule("hobby")

/** The AI assistant: LangGraph4j graph + LangChain4j adapters for Ollama, RAG over the database. */
lazy val chatbot = domainModule("chatbot")
  .settings(libraryDependencies ++= Seq(
    "org.bsc.langgraph4j" % "langgraph4j-core"   % langgraph4j,
    "dev.langchain4j"     % "langchain4j"        % langchain4j,
    "dev.langchain4j"     % "langchain4j-ollama" % langchain4j
  ))

/** The Play application: routes, composition root, start-up seeding. */
lazy val bootstrap = (Project("bootstrap", file("bootstrap")))
  .enablePlugins(PlayScala)
  .dependsOn(core, platform, media, profile, page, projects, post, mailbox, hobby, chatbot)
  .settings(common,
    name := "portfolio",
    PlayKeys.playDefaultPort := 9000,
    libraryDependencies ++= Seq(filters),
    Universal / javaOptions ++= Seq("-Dpidfile.path=/dev/null")
  )

lazy val root = (Project("portfolio-backend", file(".")))
  .aggregate(core, platform, media, profile, page, projects, post, mailbox, hobby, chatbot, bootstrap)
  .settings(publish / skip := true)
