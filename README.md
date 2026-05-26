# sbkmp — Lined Text Editor

A Kotlin Multiplatform project with three targets:

- **composeApp** — native desktop app (Compose Multiplatform, JVM)
- **web** — browser editor (Kotlin/JS)
- **server** — Spring Boot backend that serves the browser editor and handles file I/O

The browser editor reads and writes files on the machine running the server. Filenames must be plain names with no path separators and must end in `.txt` (e.g. `notes.txt`). Files are relative to the server's working directory.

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
