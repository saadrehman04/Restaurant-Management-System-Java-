# Restaurant Management System

Desktop app for a restaurant, built with JavaFX and MySQL, with separate dashboards for customers and employees.

## What's in it

**Customers** can place orders, check out, follow their orders, send complaints and feedback, and edit their profile.

**Employees** can manage orders and deliveries, answer complaints, read feedback and edit their profile.

Passwords are checked against bcrypt hashes.

## Built with

Java 17, JavaFX 17, MySQL 8, JDBC, Maven

## Run it locally

You need JDK 17, Maven and MySQL 8.

1. Clone the repo:

   ```bash
   git clone https://github.com/saadrehman04/Restaurant-Management-System-Java-.git
   cd Restaurant-Management-System-Java-
   ```

2. Create the database:

   ```bash
   mysql -u root -p < database_schema.sql
   ```

3. Make the password column long enough for bcrypt hashes, which are 60 characters:

   ```sql
   ALTER TABLE projDb.User MODIFY password VARCHAR(60) NOT NULL;
   ```

4. Put your MySQL username and password in `src/main/resources/database.properties`.

5. In `pom.xml`, delete the `<options>` block under `javafx-maven-plugin`. It points to a JavaFX folder on one Windows computer.

6. Start the app:

   ```bash
   mvn clean javafx:run
   ```

There's no sign-up screen or sample data. Before you can log in, add a row to `User` with a bcrypt password hash, then a matching row in `Customer` or `Employee`.

## Where things live

| Path | Contents |
| :-- | :-- |
| `src/main/java/com/restaurant/controller` | One controller per screen |
| `src/main/java/com/restaurant/util` | Database connection |
| `src/main/resources/fxml` | Screen layouts |
| `database_schema.sql` | Database tables |

## Status

The code also has controllers for employee menu and reservation screens, but their layouts aren't finished.
