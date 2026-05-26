# sbkmp — Lined Text Editor

This is a simple example app to test developing a Spring Boot server with a built-in JavaScript frontend.

A Kotlin Multiplatform project with three targets:

- **composeApp** — native desktop app (Compose Multiplatform, JVM)
- **web** — browser editor (Kotlin/JS)
- **server** — Spring Boot backend that serves the browser editor and handles file I/O

The browser editor reads and writes files on the machine running the server. Filenames must be plain names with no path separators and must end in `.txt` (e.g. `notes.txt`). Files are relative to the server's working directory.

## Libraries

| Library | Version | Used in |
|---|---|---|
| [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) | 2.0.21 | all modules |
| [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/) | 1.7.0 | composeApp |
| [Spring Boot](https://spring.io/projects/spring-boot) | 3.3.5 | server |
| [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | 1.7.3 | web |
| [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | 1.9.0 | web, composeApp |
| [Jackson](https://github.com/FasterXML/jackson) | (managed by Spring Boot) | server |

## Architecture

```
sbkmp/
├── composeApp/   # Desktop app (Compose Multiplatform, JVM)
├── web/          # Browser frontend (Kotlin/JS)
└── server/       # Backend (Spring Boot)
```

### composeApp

A native desktop application using Compose Multiplatform. The shared `LinedTextEditor` composable (in `commonMain`) renders a synchronized line-number gutter alongside a `BasicTextField`, using a shared `ScrollState` so both scroll together. The desktop entry point (`desktopMain`) wraps it in a `Window` with a File menu and uses AWT `FileDialog` for open/save.

### web

A Kotlin/JS (IR compiler) module that builds to a single `web.js` bundle via webpack. It constructs the editor UI by directly manipulating the DOM and uses `XMLHttpRequest` inside `suspendCancellableCoroutine` wrappers to load and save files through the server's REST API.

### server

A Spring Boot application with a single `FileController` that exposes two endpoints:

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/file?path=<name>` | Read a `.txt` file and return its contents as JSON |
| `POST` | `/api/file` | Write a `.txt` file with the JSON body `{"path":…,"content":…}` |

Filenames are validated server-side: path separators are rejected and the name must end in `.txt`. Files are resolved relative to the server's working directory.

At build time, Gradle's `processResources` task depends on `:web:jsBrowserDistribution`, which compiles the Kotlin/JS frontend and copies the resulting `web.js` bundle into `static/` inside the server JAR. Spring Boot serves everything under `static/` as static resources, so the browser editor and the API are delivered from the same JAR on the same port with no CORS configuration needed.

## Requirements

- JDK 17+
- No other tools required — the Gradle wrapper (`./gradlew`) downloads everything else

## Build

Build the fat JAR (this also compiles the Kotlin/JS browser bundle and packages it inside):

```bash
./gradlew :server:bootJar
```

The output is at:

```
server/build/libs/server-0.0.1-SNAPSHOT.jar
```

## Copy to a server

```bash
scp server/build/libs/server-0.0.1-SNAPSHOT.jar user@host:/opt/sbkmp/
```

## Start

```bash
java -jar /opt/sbkmp/server-0.0.1-SNAPSHOT.jar
```

The server listens on port 8080 by default. To use a different port:

```bash
java -jar server-0.0.1-SNAPSHOT.jar --server.port=9090
```

To run in the background and keep it running after logout:

```bash
nohup java -jar /opt/sbkmp/server-0.0.1-SNAPSHOT.jar > sbkmp.log 2>&1 &
```

## Access

Open a browser and navigate to:

```
http://<host>:8080/
```

Type a filename (e.g. `notes.txt`) in the toolbar, then use the **Load** and **Save** buttons to read and write files on the server.

## Run desktop app locally

```bash
./gradlew :composeApp:run
```
