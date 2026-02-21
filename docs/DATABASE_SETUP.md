# Database Setup Guide for Chèques Numériques Application

## Prerequisites

1. **MySQL Server** (version 5.7 or higher)
   - Download: https://dev.mysql.com/downloads/mysql/
   - Or use: `brew install mysql` (macOS) or `apt-get install mysql-server` (Linux)

2. **MySQL JDBC Driver** (mysql-connector-java)
   - Download: https://dev.mysql.com/downloads/connector/j/
   - Or via Maven: Add to your project dependencies

3. **Java Development Kit (JDK)** 11 or higher
   - Download: https://www.oracle.com/java/technologies/javase-jdk11-downloads.html

## Step 1: Start MySQL Server

### Windows
```bash
# Start MySQL service
net start MySQL80
# Or use MySQL Workbench GUI
```

### macOS
```bash
# Start MySQL
brew services start mysql
# Or manually
/usr/local/mysql/support-files/mysql.server start
```

### Linux
```bash
sudo systemctl start mysql
# Or
sudo service mysql start
```

### Verify MySQL is Running
```bash
mysql -u root -p
# If you can connect, type: EXIT
```

## Step 2: Create the Database

Open MySQL command line and execute:

```sql
-- Create database
CREATE DATABASE cheques_numeriques DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Use the database
USE cheques_numeriques;

-- Run the schema script
source /path/to/src/database/schema.sql;

-- Verify tables were created
SHOW TABLES;
```

Or run the SQL file directly:
```bash
mysql -u root -p cheques_numeriques < src/database/schema.sql
```

## Step 3: Configure Database Connection

Edit `/src/database/DatabaseConnection.java` and update:

```java
private static final String URL = "jdbc:mysql://localhost:3306/cheques_numeriques";
private static final String USER = "root";
private static final String PASSWORD = ""; // Leave empty if no password, or set your password
```

**Important**: If your MySQL root user has a password, update the PASSWORD field.

## Step 4: Add MySQL JDBC Driver to Classpath

### For IDE (IntelliJ IDEA, Eclipse, NetBeans):
1. Download mysql-connector-java JAR
2. Project Structure → Libraries → Add JAR
3. Select the mysql-connector-java JAR file

### For Command Line:
```bash
javac -cp mysql-connector-java-8.0.33.jar src/**/*.java
java -cp .:mysql-connector-java-8.0.33.jar application.ChequeApplication
```

### For Maven Project:
Add to `pom.xml`:
```xml
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>8.0.33</version>
</dependency>
```

## Step 5: Run the Application

```bash
java application.ChequeApplication
```

## Troubleshooting

### Issue: "MySQL JDBC Driver not found"
**Solution**: 
- Ensure mysql-connector-java JAR is in your classpath
- Check IDE project structure for library configuration
- Run with explicit classpath: `java -cp .:mysql-connector-java-8.0.33.jar application.ChequeApplication`

### Issue: "Failed to connect to database"
**Solution**:
- Check if MySQL server is running: `mysql -u root -p`
- Verify database exists: `SHOW DATABASES;`
- Check credentials in DatabaseConnection.java
- Ensure database name is correct: `cheques_numeriques`

### Issue: "Access denied for user 'root'@'localhost'"
**Solution**:
- Your MySQL root user has a password
- Update PASSWORD field in DatabaseConnection.java
- Or create a new user: 
  ```sql
  CREATE USER 'cheque_user'@'localhost' IDENTIFIED BY 'password123';
  GRANT ALL PRIVILEGES ON cheques_numeriques.* TO 'cheque_user'@'localhost';
  FLUSH PRIVILEGES;
  ```
  Then update DatabaseConnection.java with these credentials

### Issue: "Database 'cheques_numeriques' doesn't exist"
**Solution**:
- Run the schema creation script again
- Or execute manually:
  ```bash
  mysql -u root -p < src/database/schema.sql
  ```

### Issue: Application shows blank UI
**Solution**:
- Check application console for database connection errors
- Verify all previous troubleshooting steps
- The UI will show a message if database is not connected

## Database Schema

The application uses 4 main tables:

- **Compte**: User accounts
- **ChequeNumerique**: Digital checks with statuses (BROUILLON, EN_ATTENTE, CONFIRME, ENCAISSÉ, ANNULÉ)
- **ConfirmationCheque**: OTP confirmation history
- **AuditLog**: All transactions for audit trail

## Testing the Connection

Run this simple test:
```bash
java -cp .:mysql-connector-java-8.0.33.jar database.DatabaseConnection
```

Should output: `Database connection established successfully`

## Next Steps

Once the database is connected:
1. Click "Nouveau Chèque" to create a check
2. Fill in check details (number, amount, beneficiary, etc.)
3. Click "Signer" to sign and confirm
4. Enter OTP when prompted
5. Check will be marked as CONFIRME (Confirmed)

## Support

For more information, consult:
- MySQL Documentation: https://dev.mysql.com/doc/
- JavaFX Documentation: https://openjfx.io/
- JDBC Documentation: https://docs.oracle.com/en/java/javase/11/docs/api/java.sql/module-summary.html
