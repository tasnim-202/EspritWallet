# Chèques Numériques - Digital Check Management System
## JavaFX Application Setup Guide

### Project Overview
This is a complete JavaFX desktop application for managing digital checks (chèques numériques) with numerical signatures, OTP confirmation workflow, and audit trails. The system is designed similar to Tunisia's Flouci wallet app for secure check management.

### Prerequisites
- **Java 11 or higher** (JDK 11+)
- **JavaFX SDK 21** (or your preferred version)
- **MySQL Server 5.7+** running on localhost
- **XAMPP** (includes MySQL)
- **IDE**: IntelliJ IDEA, Eclipse, or NetBeans

### Step 1: Database Setup

#### 1.1 Start MySQL Server
Using XAMPP:
```bash
# Windows
# Open XAMPP Control Panel and click "Start" next to MySQL

# macOS/Linux
sudo /Applications/XAMPP/xamppfiles/bin/mysql.server start
```

#### 1.2 Create Database and Tables
```bash
# Connect to MySQL
mysql -u root -p

# Then execute the schema.sql file:
source /path/to/schema.sql
```

Or execute the SQL commands directly:
```sql
mysql -u root < src/database/schema.sql
```

Verify the database was created:
```bash
mysql -u root
> SHOW DATABASES;
> USE cheques_numeriques;
> SHOW TABLES;
```

### Step 2: JavaFX Configuration

#### 2.1 IDE Setup (IntelliJ IDEA)
1. **Create a new JavaFX Project**
   - File → New → Project
   - Select "JavaFX" template
   - Set JDK to Java 11 or higher

2. **Add JavaFX SDK**
   - Download JavaFX SDK from https://gluonhq.com/products/javafx/
   - Extract to a location (e.g., `/opt/javafx-sdk-21` or `C:\javafx-sdk-21`)

3. **Configure Project Settings**
   - Project Structure → Libraries → New → Java
   - Select the JavaFX SDK directory
   - Add as library

4. **VM Options**
   - Run → Edit Configurations
   - Add VM options: `--module-path /path/to/javafx-sdk/lib --add-modules javafx.controls,javafx.fxml`

#### 2.2 IDE Setup (NetBeans)
1. Tools → Plugins → Search "JavaFX"
2. Install JavaFX Scene Builder plugin
3. Tools → Options → Java → JavaFX → Set JavaFX SDK Path

### Step 3: Project Structure

Create the following folder structure:
```
ChequesNumeriques/
├── src/
│   ├── application/
│   │   └── ChequeApplication.java
│   ├── database/
│   │   ├── DatabaseConnection.java
│   │   └── schema.sql
│   ├── dao/
│   │   ├── ChequeNumeriqueDAO.java
│   │   └── ConfirmationChequeDAO.java
│   ├── model/
│   │   ├── Compte.java
│   │   ├── ChequeNumerique.java
│   │   └── ConfirmationCheque.java
│   ├── util/
│   │   ├── EncryptionUtil.java
│   │   ├── DigitalSignatureUtil.java
│   │   ├── OTPUtil.java
│   │   └── ValidationUtil.java
│   └── view/
│       ├── DashboardController.java
│       ├── ChequeFormController.java
│       ├── ConfirmationDialogController.java
│       └── DetailViewController.java
└── lib/
    └── mysql-connector-java-8.0.xx.jar
```

### Step 4: Dependencies

#### 4.1 MySQL JDBC Driver
1. Download MySQL Connector/J from https://dev.mysql.com/downloads/connector/j/
2. Extract and add `mysql-connector-java-x.x.xx.jar` to your project's classpath

**In IntelliJ:**
- Project Structure → Libraries → New → Java
- Select the MySQL JAR file

**In command line (Maven):**
```xml
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <version>8.0.33</version>
</dependency>
```

#### 4.2 JavaFX Libraries
Already included in JavaFX SDK (javafx.controls, javafx.fxml, javafx.graphics)

### Step 5: Running the Application

#### 5.1 Using IDE
1. Right-click `ChequeApplication.java`
2. Select "Run 'ChequeApplication.main()'"

#### 5.2 Using Command Line
```bash
# Compile
javac -d bin --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls src/**/*.java

# Run
java -cp bin:/path/to/mysql-connector.jar --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls application.ChequeApplication
```

### Step 6: Feature Walkthrough

#### 6.1 Dashboard Screen
- View all digital checks in a table
- Filter by status (Brouillon, En Attente, Confirmé, Encaissé, Annulé)
- Search checks by number, beneficiary, or amount
- Quick actions for each check

#### 6.2 Create New Check
1. Click "Nouveau Chèque"
2. Fill in check details (amount, beneficiary, dates)
3. Choose to "Enregistrer Brouillon" (save as draft) or "Signer et Confirmer"

#### 6.3 Sign and Confirm
1. Digital signature generated using SHA-256 hash
2. OTP (One-Time Password) sent to email
3. 6-digit code valid for 5 minutes
4. Maximum 3 attempts to enter correct code

#### 6.4 View Check Details
- Complete check information
- Digital signature verification status
- Confirmation history with timestamps
- Print or copy signature functionality

### Security Features

#### Implemented Security Measures:
1. **Digital Signatures**: SHA-256 hashing of check data
2. **OTP Generation**: 6-digit code with 5-minute expiry
3. **Attempt Limiting**: Maximum 3 OTP verification attempts
4. **Database Validation**: All inputs validated before storage
5. **Audit Logging**: Complete transaction history in database
6. **Status Management**: Checks can only be modified in BROUILLON status

#### Best Practices:
- Change default MySQL password after setup
- Use HTTPS in production for email OTP delivery
- Implement proper user authentication (not included in this version)
- Add rate limiting for OTP requests
- Use prepared statements (already implemented in DAO layer)

### Troubleshooting

#### Issue: "Connection refused" Error
**Solution:**
- Ensure MySQL is running: `mysql -u root -p`
- Check database credentials in `DatabaseConnection.java`
- Verify localhost:3306 is accessible

#### Issue: "ClassNotFoundException: com.mysql.jdbc.Driver"
**Solution:**
- Add MySQL Connector JAR to project classpath
- Ensure correct import: `Class.forName("com.mysql.cj.jdbc.Driver")`

#### Issue: JavaFX Modules Not Found
**Solution:**
- Add VM options: `--module-path /path/to/javafx-sdk/lib --add-modules javafx.controls,javafx.fxml`
- Verify JavaFX SDK path is correct

#### Issue: OTP Never Expires
**Solution:**
- Check system clock/time synchronization
- Verify countdown logic in `ConfirmationDialogController`

### Testing Scenarios

#### Scenario 1: Create and Confirm Check
1. New check: CHQ001001, 500 TND, Ali Ben Mohamed
2. Accept OTP (displayed in console)
3. Verify status changes to "CONFIRME"

#### Scenario 2: Exceeded Attempts
1. Enter wrong OTP 3 times
2. Verify check status remains "EN_ATTENTE"
3. Click "Renvoyer le Code" to reset

#### Scenario 3: Expired OTP
1. Create check and wait 5+ minutes
2. Try to confirm with OTP
3. Verify "OTP expiré" error message

### Performance Optimization

#### Database Optimization:
- Indexed columns: `emetteur_id`, `statut`, `date_emission`
- Use pagination for large datasets (recommended >10000 records)
- Archive old checks to separate table

#### JavaFX Optimization:
- Load data on background thread for large datasets
- Use `Task` class for long-running operations
- Cache frequently accessed data

### Future Enhancements

1. **User Authentication**: Add login with secure password hashing
2. **Multi-language Support**: Implement i18n for French/Arabic
3. **Export Features**: PDF generation for checks
4. **API Integration**: REST API for check status updates
5. **Mobile Support**: JavaFX Mobile or separate mobile app
6. **Advanced Reporting**: Analytics dashboard for check statistics
7. **Email Notifications**: Real email integration instead of simulation
8. **QR Codes**: Generate QR codes for check verification

### Support and Documentation

- **JavaFX Documentation**: https://openjfx.io/
- **MySQL Documentation**: https://dev.mysql.com/doc/
- **Java Database Connectivity**: https://docs.oracle.com/javase/tutorial/jdbc/

### License
This project is provided as-is for educational and commercial use.

### Version
**Current Version**: 1.0.0
**Last Updated**: 2026-02-10
