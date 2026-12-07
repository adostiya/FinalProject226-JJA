# CSC226 Hospital Emergency Tracker

The Maven application and its full setup, test, and launch instructions are in [`HospitalSimulatorHandout/`](HospitalSimulatorHandout/).

Quick start:

```bash
cd HospitalSimulatorHandout
mvn clean test
mvn exec:java -Dexec.mainClass=Gui.App
```

The project targets Java 17 and requires JDK 17+ and Maven 3.9+. Review the application README and [SETUP.md](HospitalSimulatorHandout/SETUP.md) before launching it. The browser server is intended for a private local academic demo; do not expose its forwarded port to an untrusted network.