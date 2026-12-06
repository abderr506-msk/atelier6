# Atelier 6 — Gestion sécurisée des comptes utilisateurs

Application web de gestion des comptes utilisateurs avec Spring Boot, React et MySQL. Jersey expose les routes REST de connexion et de consultation du profil. GraphQL permet à l’administrateur de gérer les comptes. Spring Security contrôle les accès à l’aide de jetons JWT, et les mots de passe sont hachés avec BCrypt.

## Lancer le projet

1. Démarrer Docker Desktop.
2. Ouvrir PowerShell dans le dossier `atelier6` qui contient `compose.yaml`.
3. Construire et démarrer les conteneurs.

   ```powershell
   docker compose up --build -d
   ```

4. Une fois le backend démarré, ouvrir [http://localhost:3000](http://localhost:3000).

Si le port `3000` est déjà utilisé, lancer le projet sur le port `3001`.

```powershell
$env:ATELIER_PORT = "3001"
docker compose up --build -d
```

Ouvrir ensuite [http://localhost:3001](http://localhost:3001).

## Comptes de démonstration

| Adresse e-mail | Mot de passe | Rôle | Droits |
| --- | --- | --- | --- |
| `admin@atelier.test` | `AdminAtelier2026!` | `ADMIN` | Consulter son profil, lister les comptes, créer, modifier et supprimer des comptes. |
| `membre@atelier.test` | `MembreAtelier2026!` | `MEMBRE` | Consulter son propre profil. |

Les deux comptes utilisent la même page de connexion. Un administrateur peut modifier ses informations personnelles. Son rôle administrateur et son propre compte sont protégés contre le retrait du rôle et la suppression.

Pour tester le parcours complet, se connecter en tant qu’administrateur, créer un compte membre, modifier son nom, puis se connecter avec ce compte pour vérifier son espace.

## Captures d’écran

### Page de connexion
![Page de connexion](interfaces/im1.PNG)
### espace membre
![Page de connexion](interfaces/im2.PNG)
### espace admin
![Page de connexion](interfaces/im3.PNG)
### formulaire d'ajout utilisateur
![Page de connexion](interfaces/im4.PNG)
### Page de connexion
### la fonction update des profils chez admin
![Page de connexion](interfaces/im5.PNG)


## Diagramme de classes

```mermaid
classDiagram
    class Compte {
        Long id
        String nom
        String email
        String motDePasseHash
        Role role
    }

    class Role {
        <<enumeration>>
        ADMIN
        MEMBRE
    }

    class CompteRepository
    class CompteService
    class ProfilResource
    class GestionComptes

    ProfilResource --> CompteService
    GestionComptes --> CompteService
    CompteService --> CompteRepository
    CompteRepository --> Compte
    Compte --> Role
```

Chaque compte possède une adresse e-mail unique et un rôle. Le rôle détermine les opérations autorisées côté serveur.

## Étapes de l’atelier

| Étape | Réalisation |
| --- | --- |
| 1. Diagramme de classes | Modélisation des comptes, des rôles et des dépendances entre les couches. |
| 2. Entités JPA | Création de l’entité `Compte` et de l’énumération `Role`. |
| 3. Repository | Accès aux comptes MySQL avec Spring Data JPA et `JpaRepository`. |
| 4. Service | Validation des données, gestion des comptes et protection du compte administrateur. |
| 5. Sécurité | Authentification par JWT, hachage BCrypt et contrôle des droits avec Spring Security. |
| 6. API REST avec Jersey | `POST /api/connexion` pour se connecter et `GET /api/profil` pour consulter son profil. |
| 7. API GraphQL | `POST /graphql` pour lister, créer, modifier et supprimer les comptes avec le rôle `ADMIN`. |
| 8. Interface React | Formulaire de connexion, page de profil et formulaires de gestion des comptes. |

Docker Compose démarre les trois services du projet. Nginx sert le frontend React et transmet les requêtes au backend Spring Boot. MySQL conserve les comptes dans un volume Docker.

## Arrêter le projet

```powershell
docker compose down
```

Les données restent dans le volume MySQL `mysql_data`.

## Auteur

**Abderrahmane Maski**

- [GitHub](https://github.com/abdo-maski04)
- [LinkedIn](https://www.linkedin.com/in/abderrahmane-maski-4a46262b9/)