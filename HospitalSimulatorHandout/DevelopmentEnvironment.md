# Development Environment

The application is built with Maven and targets the Java 17 API. Use JDK 17 or newer and Maven 3.9 or newer. Install the VS Code Extension Pack for Java if using VS Code; Maven remains the supported build and test interface.

Run commands from `HospitalSimulatorHandout/`, where `pom.xml` is located:

```bash
mvn clean compile
mvn clean test
mvn package
mvn exec:java -Dexec.mainClass=Gui.App
```

See [SETUP.md](SETUP.md) for runtime behavior, database/layout locations, and troubleshooting. Maven writes generated output to `target/`, which is ignored by Git.
