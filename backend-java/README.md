# Banque Backend Java

Backend Java migré depuis le code Node.js existant.

## Technologie
- Spring Boot
- Maven
- PostgreSQL
- JUnit 5
- JWT pour l'authentification

## Configuration
Copiez et adaptez `src/main/resources/application.properties` ou définissez les variables d'environnement :

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`

## Commandes

```bash
cd backend-java
mvn clean package
```

Pour lancer l'application :

```bash
mvn spring-boot:run
```

Pour exécuter les tests :

```bash
mvn test
```

## Endpoints principaux
- `POST /signup`
- `POST /login`
- `POST /admin/signup`
- `POST /admin/comptes`
- `GET /comptes`
- `GET /comptes/{id}`
- `GET /comptes/{id}/solde`
- `DELETE /comptes/{id}`
- `POST /comptes/{id}/depot`
- `POST /comptes/{id}/retrait`
- `POST /transfert`
- `GET /comptes/{id}/transactions`
- `GET /admin/statistiques`
- `GET /admin/comptes`
- `PATCH /admin/comptes/{id}`
- `DELETE /admin/comptes/{id}`
