# Contributing to Cobblestone Launcher

## How to Contribute

1. **Fork** the repository
2. **Clone** your fork:
```bash
   git clone https://github.com/your-username/minecraft-launcher.git
   cd minecraft-launcher
```

3. **Create a branch** from `develop`:
```bash
   git checkout develop
   git checkout -b feature/your-feature
```

4. **Commit** with clear messages:
```bash
   git commit -m "feat: add dark mode support"
```

5. **Push** to your fork:
```bash
   git push origin feature/your-feature
```

6. **Open a Pull Request** to the `develop` branch
   - Describe what was changed
   - Attach screenshots if relevant

## Building

Both the `.jar` and the runtime (JRE) must be built with **JDK 11 or newer**.

> [!IMPORTANT]
> The commands below use JDK 26.0.1 as an example. Replace `jdk-26.0.1` in the paths with **the JDK version installed on your machine**, and use the same JDK in all the commands.

Run the commands from the project root. `--release 11` keeps the `.jar` compatible with Java 11 or newer, whichever JDK you use. Without it, the `.jar` only opens on the Java version of the JDK used to build it, or newer.

### PowerShell

Generate the executable `.jar`:
```powershell
& "C:\Program Files\Java\jdk-26.0.1\bin\javac.exe" --release 11 -encoding UTF-8 *.java
& "C:\Program Files\Java\jdk-26.0.1\bin\jar.exe" cfm Launcher.jar manifest.txt *.class resource/
```

Generate the JRE (Java executable included):
```powershell
& "C:\Program Files\Java\jdk-26.0.1\bin\jdeps.exe" --print-module-deps Launcher.jar
& "C:\Program Files\Java\jdk-26.0.1\bin\jlink.exe" --no-header-files --no-man-pages --compress=zip-6 --strip-debug --add-modules java.base,java.desktop --output jre
```

### Command Prompt (cmd)

Generate the executable `.jar`:
```bat
"C:\Program Files\Java\jdk-26.0.1\bin\javac.exe" --release 11 -encoding UTF-8 *.java
"C:\Program Files\Java\jdk-26.0.1\bin\jar.exe" cfm Launcher.jar manifest.txt *.class resource/
```

Generate the JRE (Java executable included):
```bat
"C:\Program Files\Java\jdk-26.0.1\bin\jdeps.exe" --print-module-deps Launcher.jar
"C:\Program Files\Java\jdk-26.0.1\bin\jlink.exe" --no-header-files --no-man-pages --compress=zip-6 --strip-debug --add-modules java.base,java.desktop --output jre
```

### Notes

- `jdeps` only lists the modules the launcher uses. If the list changes, update `--add-modules` in the `jlink` command.
- `--compress=zip-6` requires JDK 21 or newer. On JDK 11 to 20, use `--compress=2` instead.
- The generated JRE has the same Java version as the JDK used to build it.
- `jlink` fails if the `jre` folder already exists. Delete or rename it first.
- The generated JRE only works on the system it was built for, and only runs the launcher, not the game.
- The Windows `.exe` looks for the JRE in `runtime/jre-minecraft-launcher`, next to it.

## Commit Standards

- `feat:` new feature
- `fix:` bug fix
- `docs:` documentation
- `refactor:` code refactoring
- `test:` tests

## Allowed Branches for Contributors

- `feature/*` ← create new features here
- `bugfix/*` ← fix bugs here

❌ DO NOT create PRs directly to `main`
