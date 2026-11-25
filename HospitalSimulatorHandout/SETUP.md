# Setup

## Prerequisites

- JDK 17 or newer (`java -version`)
- Maven 3.9 or newer (`mvn -version`)
- Git

## Build and test

Run every command from `HospitalSimulatorHandout/`, the directory containing `pom.xml`:

```bash
mvn clean compile
mvn clean test
```

## Where the data lives

- `data/hospital.db` is the SQLite database. It is created automatically and is ignored by Git.
- `data/sample/hospital-layout.csv` contains the committed sample hospital layout.
- `data/live/hospital-layout.csv` is written when saving and is ignored by Git.
- Patient, staff, treatment-history and waiting-room sample data are created by `persistence.SampleDataLoader`.

The sample rows are inserted into SQLite the first time `PersistenceService.loadSampleData()` runs when the patients table is empty. To start over, remove `data/hospital.db` while the application is closed. Persistence tests use temporary databases and do not touch the live database.

## Troubleshooting

1. **`release version 17 not supported` or `invalid target release`**: Maven is using an older JDK. Set `JAVA_HOME` to a JDK 17 install and retry.
2. **Tests cannot find `data/sample/hospital-layout.csv`**: run Maven from `HospitalSimulatorHandout/`.
3. **`No suitable driver` or `ClassNotFoundException: org.sqlite.JDBC`**: reload the Maven project and run `mvn clean compile` to resolve `sqlite-jdbc`. Do not add the jar manually.
4. **`database is locked`**: close other applications using `data/hospital.db`, then retry.
5. **Dependencies will not download**: check the network or proxy, then run `mvn -U clean test`.
