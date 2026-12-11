# Exécution de la Partie 3

## Prérequis

- JDK 17 (`java -version`)
- Maven Wrapper fourni (`mvnw.cmd`) ou Maven 3.9+
- Port 8080 libre (ou variable `PORT`)

## Démarrage

```powershell
cd C:\Users\samer\Desktop\AtelierCampus
java -jar target\AtelierCampus.jar
```

Attendre la ligne `Started AtelierCampusApplication`, puis ouvrir :

- application : <http://localhost:8080/>
- vérifications HTTP : <http://localhost:8080/verification.html>

## Compilation et tests

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

Résultat attendu : **36 tests**, 0 échec, 0 erreur. Le JAR est produit sous
`target/AtelierCampus.jar`.

## Réinitialisation de la base

```powershell
# Arrêter l'application (Ctrl+C ou Stop-Process)
Remove-Item database\ateliercampus-p3* -Force
java -jar target\AtelierCampus.jar
```

## Variables d’environnement

| Variable | Valeur par défaut |
|---|---|
| `PORT` | `8080` |
| `ATELIERCAMPUS_JDBC_URL` | `jdbc:h2:file:./database/ateliercampus-p3;AUTO_SERVER=TRUE;LOCK_TIMEOUT=10000` |
| `ATELIERCAMPUS_DB_USER` | `sa` |
| `ATELIERCAMPUS_DB_PASSWORD` | (vide) |

## Vérifications rapides

```powershell
# Catalogue public
Invoke-RestMethod http://localhost:8080/api/ateliers

# 401 sans session
try { Invoke-WebRequest http://localhost:8080/api/mes-inscriptions } catch { $_.Exception.Response.StatusCode.value__ }

# 404 atelier inconnu
try { Invoke-WebRequest http://localhost:8080/api/ateliers/99999 } catch { $_.Exception.Response.StatusCode.value__ }
```

## Preuve de concurrence HTTP

```powershell
node scripts\test-concurrence-http.mjs
```

Le script crée un atelier de capacité 1 avec un gestionnaire, connecte deux
étudiants dans deux jars de cookies distincts, lance les deux inscriptions en
parallèle, puis vérifie les statuts **201 / 409** et l’unicité de l’inscription
confirmée. La preuve est écrite dans `evidence/concurrence-http.json`.

## Captures réelles

```powershell
node scripts\captures-partie3.mjs
```

Nécessite Google Chrome et `playwright-core` (installation locale :
`npm install playwright-core --no-save`). Les images sont écrites dans
`documentation/screenshots/partie3/` avec un journal JSON.
