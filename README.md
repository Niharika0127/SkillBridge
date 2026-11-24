# SkillSwap – Console-Based Student Skill Exchange Platform

Core Java + JDBC + MySQL. This version uses **no Maven and no .bat files**. Run it from the VS Code integrated terminal using the commands below.

## 1. Prerequisites
- JDK 17 or newer. In a terminal, `java -version` and `javac -version` should both work.
- MySQL Server running locally.
- MySQL Connector/J `.jar` file (put your downloaded JAR inside the project's `lib` folder).
- VS Code (or another editor and a terminal).

## 2. Create the database
Run the SQL statements in `database/skillswap_schema.sql` using MySQL Command Line Client or MySQL Workbench. Then verify:

```sql
USE skillswap;
SHOW TABLES;
```

The schema creates: `users`, `skills`, `user_skills`, `bookings`, `reviews`, and `messages`.

## 3. Configure the JDBC connection
Open `src/main/resources/db.properties` and set your MySQL username and password:

```properties
db.url=jdbc:mysql://localhost:3306/skillswap?useSSL=false&allowPublicKeyRetrieval=true
db.user=root
db.password=YOUR_MYSQL_PASSWORD
```

Save the file. Do not share your database password publicly.

## 4. Compile and run from VS Code (Windows PowerShell)
1. Open the extracted `skillswap` project folder in VS Code (the folder containing `src`, `lib`, and `database`).
2. Select **Terminal → New Terminal**. The following commands assume the terminal is PowerShell and that its current directory is the project root.
3. Make sure your MySQL Connector/J JAR is inside `lib`.
4. Run these commands:

```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$javaFiles = Get-ChildItem -Path 'src/main/java' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp 'lib/*' -d out $javaFiles
```

If compilation succeeds, start the application:

```powershell
java -cp 'out;lib/*;src/main/resources' com.skillswap.main.SkillSwapApp
```

**Important:** Run the compile command again whenever you change Java source files, then run the `java` command again. If `javac` reports errors, fix those before starting the app.

## 5. What the project layers do
- `model/`: Java objects such as Student, Skill, Booking, Review, and Message.
- `main/`: console menus and the application entry point.
- `service/`: business rules and application operations.
- `dao/`: SQL queries and database CRUD operations.
- `database/`: JDBC connection setup.
- `exception/`: custom exceptions.
- `concurrency/`: multithreading examples and booking tasks.
- `util/`: validation, input, display, date, and password helper classes.

The application flow is: Menu → Service → DAO → DBConnection → MySQL.

## 6. Sample data
On first start, if the database has no students, the application offers to load sample data. The sample student password is `pass123`; the sample admin is `admin@skillswap.edu` / `admin123` (if created by the application). Change demo credentials before any real use.

## 7. Troubleshooting
- **`javac` is not recognized:** install a JDK and configure Windows PATH, then reopen VS Code.
- **No suitable driver / driver not found:** confirm the MySQL Connector/J `.jar` is inside `lib`.
- **Access denied:** check `db.user` and `db.password` in `db.properties`.
- **Unknown database `skillswap`:** execute `database/skillswap_schema.sql` first.
- **Connection refused:** make sure MySQL Server is running and the JDBC URL/port are correct.

No Maven, Gradle, Spring Boot, or batch launcher is required.
