# 🏛 Agence Immobilière en ligne — TP 22

Application web d'annonces immobilières **sans intermédiaire** : le propriétaire
publie lui-même son annonce (avec son téléphone et son WhatsApp), le visiteur
trouve l'offre et **contacte directement le vendeur** (appel, WhatsApp ou
messagerie du site). Quand l'affaire est conclue, le propriétaire retire
l'annonce : elle quitte la recherche.

**Version avancée** — les fonctions des grands portails, en plus :

| Fonction | Description |
|---|---|
| 📷 **Photos** | 1 à 8 photos par annonce (galeries, vignettes) + **photo jointe dans la messagerie** |
| 🗺️ **Localisation exacte** | position GPS posée sur la carte au moment de la publication, carte Leaflet sur la fiche |
| 🔍 **Recherche avancée** | surface min, tris (prix, surface, prix/m², récence), **« les plus proches d'un point »** (rayon km, géolocalisation), vue **liste / carte** |
| 📊 **Radar de prix** | « -18 % sous le prix moyen de la ville » calculé en direct |
| 🔎 **Score d'exactitude** | 0-100 : photos, position, description, cohérence du prix, contact, vérification admin |
| 💸 **Historique du prix** | courbe d'évolution + badge « prix en baisse » |
| ⚖️ **Comparateur** | coche 2-4 annonces → verdict « meilleure affaire » /100 |
| 🏦 **Simulateur de crédit** | mensualité et coût total du crédit sur la fiche |
| 🔔 **Alertes e-mail** | « enregistrer cette recherche » → e-mail à chaque annonce correspondante |
| ⭐ **Favoris** | coups de cœur sauvegardés |
| 🤖 **Assistant de choix** | 3 questions (budget, ville, profil) → top 3 **avec les raisons** |
| 💰 **Estimation en ligne** | fourchette de prix basée sur le marché réel de la ville |
| 🚩 **Signalements** | tout compte signale une annonce suspecte ; l'admin **retire l'annonce fausse** ou rejette |
| ✅ **Vérification admin** | badge « annonce vérifiée » sur les fiches |
| 👁 **Compteur de vues** | statistiques dans l'espace propriétaire |
| 🏅 **Badges** | 🆕 Nouveau (48 h), ❤️ Coup de cœur, ✅ Vérifiée, 💸 Prix en baisse |

**Stack :** Spring Boot 3.5.5 · Java 21 · Spring Security (RBAC) · Thymeleaf ·
JPA/Hibernate · H2 (dev) / MySQL 8 (profil `mysql`) · Leaflet/OpenStreetMap ·
JUnit 5 · WAR (Tomcat 10)

**Racine unique du projet :** `C:\agence-immobiliere` — code Java, vues,
tests et configuration sont tous dans ce dossier, ouvrable tel quel dans
IntelliJ IDEA. Les photos envoyées sont stockées dans `C:\agence-immobiliere\uploads\`.

---

## 1. Compilation et tests

```powershell
# JAVA_HOME doit pointer sur un JDK 21
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"

cd C:\agence-immobiliere
.\mvnw.cmd test        # 23 tests unitaires + d'integration
.\mvnw.cmd package     # genere target\agence-immobiliere-1.0.0.war
```

## 2. Exécution embarquée (développement rapide)

```powershell
.\mvnw.cmd spring-boot:run
# → http://localhost:8080
```

## 3. Déploiement sur Tomcat 10 externe (mode de référence — IntelliJ IDEA)

1. **Ouvrir le projet** : `File → Open` → sélectionner le dossier `C:\agence-immobiliere`
   (projet Maven ; IntelliJ importe le `pom.xml` automatiquement).
2. **JDK** : `File → Project Structure → Project SDK` → JDK 21.
3. **Configurer le serveur Tomcat 10** :
   - `Run → Edit Configurations → + → Tomcat Server → Local` ;
   - **Application server** : `Configure…` → pointer vers l'installation
     Tomcat 10 (ex. `C:\Program Files\Apache Software Foundation\Tomcat 10.0`) ;
   - onglet **Deployment → + → Artifact : agence-immobiliere:war exploded** ;
   - **Application context** : `/` (l'application répond sur `http://localhost:8080`).
4. **Lancer** : bouton ▶ vert → le navigateur ouvre l'accueil.
5. *(Alternative WAR classique)* : `.\mvnw.cmd package` puis déposer
   `target\agence-immobiliere-1.0.0.war` dans `webapps\` de Tomcat.

> Le projet est déjà packagé en **WAR** (`SpringBootServletInitializer`),
> Tomcat est en scope `provided` : rien à changer pour le déploiement externe.

## 4. Comptes de démonstration (DataLoader)

| Profil | E-mail | Mot de passe | Ce qu'il fait |
|---|---|---|---|
| PROPRIÉTAIRE | `proprietaire@agence.tn` | `proprio123` | Publie et gère ses annonces, répond aux messages |
| PROPRIÉTAIRE 2 | `proprietaire2@agence.tn` | `proprio123` | Idem (2ᵉ vendeur) |
| CLIENT | `client@agence.tn` | `client123` | Recherche et contacte directement les vendeurs |
| ADMIN | `admin@agence.tn` | `admin123` | Comptes, modération, statistiques |

L'inscription publique (`/inscription`) permet de choisir son profil :
**PROPRIÉTAIRE** (je publie) ou **CLIENT** (je cherche).

## 5. Profil MySQL (contrainte C02)

La base par défaut est **H2 en mémoire** (aucun serveur requis). Pour MySQL 8 :

```powershell
# 1. creer la base (MySQL tourne, ex. via XAMPP) :
#    CREATE DATABASE agence_immobiliere;
# 2. lancer avec le profil mysql :
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"
```

Réglages dans `src/main/resources/application-mysql.yml` :
`jdbc:mysql://localhost:3306/agence_immobiliere` — utilisateur `root` / mot de passe `root`.

## 6. Architecture du code

```
src/main/java/com/agence/
├── AgenceApplication.java        # point d'entree (SpringBootServletInitializer)
├── config/                       # SecurityConfig (RBAC), AgenceUserDetailsService,
│                                 # GlobalModelAttributes (badges), WebMvcConfig
│                                 # (fichiers /uploads/), DataLoader (demo complete)
├── model/                        # 9 entites JPA (BienImmobilier, Utilisateur,
│                                 # Message, Adresse, Favori, Signalement,
│                                 # HistoriquePrix, RechercheEnregistree) + enums
│                                 # (Role, StatutBien, TypeBien, MotifSignalement,
│                                 # StatutSignalement)
├── repository/                   # 7 repositories (biens, utilisateurs, messages,
│                                 # favoris, signalements, historique, recherches)
├── service/                      # BienService, MessageService, RechercheService
│                                 # (filtres + geo-tri), AnalyseService (radar,
│                                 # exactitude, estimation, comparateur),
│                                 # AssistantService, AlerteService, StorageService
│                                 # (photos), NotificationService
└── web/                          # Auth, Home, Recherche, Bien, Proprietaire,
                                  # Message, Admin, Favori, Comparateur,
                                  # Assistant, Estimation + vues Thymeleaf

src/main/resources/templates/
├── home, login, inscription, recherche, bien
├── assistant, estimation, comparateur, favoris, mes-recherches
├── proprietaire/   (espace, form)      # publication avancee + stats
├── messagerie/     (boite, fil)        # texte + photo jointe
└── admin/          (tableau, annonces, comptes, signalements)

uploads/                           # photos des annonces (biens/) et messages (messages/)
```

### Logique métier (sans intermédiaire)

1. Le **propriétaire** crée son compte et publie son annonce : titre, prix > 0,
   surface, **1 à 8 photos**, **position exacte sur la carte** (clic),   équipements, caractéristiques (s. de bain, étage, année), téléphone
   obligatoire, WhatsApp optionnel → statut `DISPONIBLE`, visible dans la
   recherche. Chaque prix est enregistré dans l'**historique** et déclenche
   les **alertes e-mail** des recherches correspondantes.
2. Le **visiteur** utilise la **recherche avancée** (ville, budget, type,
   pièces, surface, **distance depuis un point**, tris, vue carte) et ouvre
   la fiche : galerie, carte, **radar de prix**, **score d'exactitude**,
   courbe de prix, **simulateur de mensualité**, favori ⭐, signalement 🚩 —
   puis boutons **📞 Appeler**, **🟢 WhatsApp**, **💬 Message**.
3. L'**assistant** classe les biens par pertinence avec les raisons ;
   l'**estimation** donne une fourchette sur le marché réel ; le
   **comparateur** décerne la meilleure affaire.
4. La **messagerie** relie les deux parties autour de l'annonce (texte et
   **photos jointes**) ; compteur de non-lus, e-mail notifié (RG11).
5. **Affaire conclue** : le propriétaire clique « Louée » ou « Vendue » →
   l'annonce **quitte la recherche**. Remise en ligne ou retrait possible.
6. L'**admin** crée/désactive les comptes, **traite les signalements**
   (retire l'annonce fausse ou rejette), **vérifie** les annonces (badge ✅),
   modère (retrait), voit les annonces vieilles de 30 jours et les stats.

## 7. Tests

| Classe | Nombre | Couverture |
|---|---|---|
| `BienValidationTest` | 9 | Prix/surface > 0, titre/téléphone/propriétaire obligatoires, statut initial, lien WhatsApp |
| `LogiqueSansIntermediaireTest` | 14 | Seul le propriétaire publie/gère, louée/vendue/archivée quitte la recherche, remise en ligne, messagerie (envoi direct, réponse, non-lus, messages vides refusés) |

**23 tests — 0 échec.**
