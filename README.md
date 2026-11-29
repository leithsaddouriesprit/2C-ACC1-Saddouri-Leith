# Projet DevOps — Gestion des projets

**Auteur :** Leith Saddouri  
**Classe :** 2C-ACC1

Application composée d'un backend Spring Boot et d'un frontend Angular.
Le pipeline Jenkins automatise les tests, l'analyse SonarQube,
la construction des images Docker et le déploiement.

## Architecture

| Composant | Conteneur | Accès local |
|---|---|---|
| Backend Spring Boot | backend-app | http://localhost:8082 |
| Frontend Angular / Nginx | frontend-app | http://localhost:8083 |
| MySQL | mysql | 127.0.0.1:3306 |
| SonarQube | sonarqube | http://localhost:9000 |

Jenkins fonctionne sous Ubuntu WSL2 sur http://localhost:8081.

Les conteneurs applicatifs et MySQL communiquent sur le réseau
Docker `devops-network`. Le backend utilise la base `test_db`
à l'adresse `mysql:3306`.

## Organisation du dépôt

- `src/` : code et tests du backend.
- `pom.xml` : dépendances Maven, JaCoCo et configuration Sonar.
- `Dockerfile` : image du backend à partir du JAR compilé.
- `.dockerignore` : limitation du contexte de construction backend.
- `frontend/` : application Angular et tests.
- `frontend/Dockerfile` : image du frontend à partir des fichiers compilés.
- `frontend/nginx.conf` : configuration Nginx et gestion des routes Angular.
- `frontend/.dockerignore` : limitation du contexte de construction frontend.
- `Jenkinsfile` : pipeline CI/CD.
- `docs/captures/` : preuves du déploiement.

## Prérequis Jenkins

L'agent Jenkins doit disposer de Git, curl et du client Docker,
avec un accès au moteur Docker.

Les outils suivants doivent être configurés dans Jenkins :

| Type | Nom dans Jenkins |
|---|---|
| JDK 21 | JAVA_HOME |
| Maven | M2_HOME |
| Node.js 24 | NodeJS-24 |

Le projet utilise npm 11.13.0.

Le serveur SonarQube est configuré dans Jenkins sous le nom `SonarQube`.

### Credentials

| ID | Type | Utilisation |
|---|---|---|
| github-credentials | Username with password | Accès au dépôt Git |
| sonarqube-token | Secret text | Analyse SonarQube |
| dockerhub-credentials | Username with password | Compte Docker Hub et token |
| mysql-root-password | Secret text | Mot de passe MySQL |

Les valeurs des secrets sont enregistrées dans Jenkins Credentials.

### Webhooks

Les deux notifications utilisent des chemins distincts sur l'URL
publique qui donne accès à Jenkins :

- GitHub vers Jenkins : `/github-webhook/`
- SonarQube vers Jenkins : `/sonarqube-webhook/`

Si l'URL du tunnel Cloudflare change, les URL des webhooks doivent
être actualisées.

## Étapes du pipeline

| Étape | Traitement |
|---|---|
| Checkout | Récupération du dépôt Git |
| Build | Compilation Maven |
| Tests | Tests backend avec H2 et couverture JaCoCo |
| Frontend | Installation npm, tests avec couverture et compilation Angular |
| Rapports de couverture | Vérification des rapports JaCoCo et LCOV |
| SonarQube | Analyse du backend et du frontend |
| Quality Gate | Validation des critères de qualité |
| Package | Production et archivage du JAR |
| Docker Build | Construction des images backend et frontend |
| Docker Push | Publication du backend dans Docker Hub privé |
| Déploiement MySQL | Démarrage du conteneur existant ou création s'il est absent |
| Déploiement backend | Téléchargement de l'image et remplacement du conteneur |
| Déploiement frontend | Remplacement du conteneur frontend |
| Vérification | Contrôles HTTP, liste des conteneurs et consultation des logs |

Un échec des tests, un rapport absent ou un Quality Gate refusé
empêche le déploiement.

MySQL est réutilisé entre les déploiements. Lors de sa création,
le pipeline utilise le volume nommé `mysql_devops_data`.

L'image backend publiée est :

`leithsaddouri/backend-app:latest`

Le dépôt Docker Hub est privé. L'image frontend `frontend-app:latest`
est construite et déployée localement par Jenkins.

## Construction locale

Depuis la racine du dépôt, produire le JAR avant l'image backend :

```bash
mvn -B clean package
docker build -t backend-app:latest .
```

Pour le frontend :

```bash
cd frontend
npm ci
npm run test:ci
npm run build
docker build -t frontend-app:latest .
```

## Commandes Docker utilisées

Le Jenkinsfile contient les commandes complètes et les variables
de configuration du déploiement.

### Publication et récupération du backend

Après authentification au registre :

```bash
docker tag backend-app:latest leithsaddouri/backend-app:latest
docker push leithsaddouri/backend-app:latest
docker pull leithsaddouri/backend-app:latest
```

Dans Jenkins, l'authentification utilise `withCredentials`
et `docker login --password-stdin`.

### Remplacement des conteneurs applicatifs

Le pipeline vérifie l'existence de chaque conteneur avant son arrêt
et sa suppression :

```bash
docker stop backend-app
docker rm backend-app

docker stop frontend-app
docker rm frontend-app
```

Les nouveaux conteneurs sont lancés avec `docker run -d`,
sur le réseau `devops-network`, avec les ports suivants :

- backend : `8082:8082` ;
- frontend : `8083:8083`.

Les paramètres MySQL et CORS sont transmis au backend
par variables d'environnement.

### Vérification du déploiement

```bash
docker ps
docker logs --tail 80 backend-app
docker logs --tail 30 frontend-app

curl -f http://localhost:8082/entreprise/all
curl -f http://localhost:8083/
curl -f http://localhost:8083/equipes
```

Le pipeline attend que MySQL accepte une requête SQL,
puis que les deux applications répondent aux requêtes HTTP.

## Validation

Le build Jenkins n° 38 s'est terminé avec `Finished: SUCCESS`.

La console confirme :

- 194 tests backend réussis, sans échec ni erreur ;
- Quality Gate SonarQube : OK ;
- publication et récupération de l'image backend ;
- disponibilité de MySQL ;
- démarrage des conteneurs backend et frontend ;
- réponses HTTP réussies sur les URL vérifiées.

### Pipeline Jenkins

![Pipeline Jenkins terminé avec SUCCESS](Downloads\vue du pipeline terminé avec SUCCESS.png)

### Conteneurs actifs

![Résultat de docker ps](Downloads\Conteneurs.png)

### Démarrage du backend

![Logs confirmant le démarrage du backend](Downloads\Démarrage du backend.png)
