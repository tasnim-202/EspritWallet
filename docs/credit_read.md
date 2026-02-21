Projet Credit_Bancaire - instructions pour construire et lancer (JavaFX)

Prérequis
- JDK 17 installé et JAVA_HOME configuré.
- Maven installé (option A) ou utilisation de l'IDE (IntelliJ). Vous pouvez aussi ajouter le Maven Wrapper (option B).

Commandes (PowerShell)

1) Vérifier Maven
```
mvn -v
```

2) Construire le projet (résout les dépendances)
```
mvn clean package -DskipTests
```

3) Lancer l'application JavaFX via le plugin JavaFX
```
mvn javafx:run
```

Remarques si `mvn` n'est pas trouvé
- Option A: installer Maven via Chocolatey (requiert privilèges administrateur):
```
choco install maven -y
mvn -v
```
- Option B (recommandée pour l'équipe): ajouter le Maven Wrapper au dépôt depuis une machine qui a Maven:
```
mvn -N io.takari:maven:wrapper:0.5.6:wrapper
```
Cela créera `mvnw`, `mvnw.cmd` et `.mvn/wrapper/...`. Ensuite on peut lancer:
```
.\mvnw.cmd clean package
.\mvnw.cmd javafx:run
```

Notes techniques
- Le `pom.xml` contient les dépendances JavaFX (javafx-controls et javafx-fxml) et la configuration du plugin `javafx-maven-plugin` (mainClass = org.example.Main).
- Si vous obtenez des erreurs de modules au runtime, assurez-vous que la classifier (`${javafx.platform}`) correspond à votre plateforme (par ex. `win`).

Si vous voulez, je peux :
- ajouter le Maven Wrapper (si vous m'autorisez à inclure les fichiers nécessaires),
- créer une configuration d'exécution IntelliJ (.run configuration) ou
- empaqueter une image native (jpackage) via le plugin.

