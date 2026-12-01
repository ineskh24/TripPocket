# TripPocket

TripPocket est une application Android qui regroupe le programme, le budget,
les lieux et les rappels d’un voyage. Elle permet aussi de partager un programme
avec un ami pour que chacun puisse y ajouter ou modifier des activités.

## Fonctionnalités

- **Voyages** · Rechercher une destination par ville ou par pays, choisir les dates
  dans un calendrier et ajouter une photo de couverture.
- **Programme** · Organiser les activités par journée, ajouter une photo et une
  adresse, consulter leur emplacement et planifier des rappels.
- **Budget** · Modifier le budget total, le répartir par catégorie, enregistrer
  les dépenses et comparer le prévu au dépensé.
- **Cartes** · Afficher les activités et les lieux d’un séjour, puis retrouver les
  pays des voyages terminés et les dates de visite sur une carte du monde.
- **Partage** · Inviter un ami par son identifiant TripPocket. Après acceptation,
  le voyage apparaît sur son accueil et les deux comptes peuvent modifier le
  programme partagé.
- **Compte et profil** · Se connecter par e-mail ou avec Google, modifier son
  profil et utiliser l’application en français ou en anglais.

## Évolution depuis le pitch

Le projet a conservé les cinq fonctions du pitch : créer un voyage,
organiser son programme, enregistrer des lieux, suivre le budget et recevoir
des rappels. Pendant le développement, j’ai ajouté la répartition du budget
par catégorie, la carte des pays visités et le programme partagé. Ces ajouts
permettent de prévoir les dépenses, de retrouver les séjours terminés et de
préparer un itinéraire à plusieurs. Les budgets et les photos de galerie
restent personnels. Le partage porte sur les activités du programme.
## Captures d’écran

| Accueil | Programme |
| --- | --- |
| ![Accueil de TripPocket](store/screenshots/01-accueil.png) | ![Frise du programme](store/screenshots/02-programme.png) |

| Budget | Carte des pays visités |
| --- | --- |
| ![Budget et dépenses par catégorie](store/screenshots/03-budget.png) | ![Carte et dates des séjours terminés](store/screenshots/04-carte.png) |

## Architecture

| Composant | Rôle |
| --- | --- |
| Kotlin, Jetpack Compose et Navigation Compose | Interface Android et navigation entre les écrans. |
| ViewModel, repository et Room | Gestion de l’état et stockage des données personnelles du voyage sur l’appareil. |
| Firebase Authentication et Cloud Firestore | Connexion, invitations et synchronisation des activités partagées. |
| WorkManager | Planification des rappels Android. |
| MapLibre, OpenFreeMap et Natural Earth | Carte détaillée des séjours et carte hors ligne des pays visités. |

## Ouvrir et compiler le projet

1. Sur GitHub, cliquer sur **Code → Download ZIP**, puis extraire l’archive.
2. Dans Android Studio, choisir **Open** et ouvrir le sous-dossier **`TripPocket/`**,
   celui qui contient `settings.gradle.kts`, `gradlew.bat` et `app/`.
3. Placer le fichier Firebase **`google-services.json`** dans **`TripPocket/app/`**,
   à côté du `build.gradle.kts` du module. Ce fichier est fourni séparément pour
   l’évaluation. Il doit correspondre à l’identifiant d’application déclaré
   dans `app/build.gradle.kts`.
4. Synchroniser Gradle et lancer l’application sur un appareil Android ou un
   émulateur. Pour tester la connexion Google, utiliser un appareil avec les
   services Google Play et une empreinte de signature autorisée dans Firebase.

Pour compiler l’APK de débogage depuis le dossier Android `TripPocket/` :

```powershell
.\gradlew.bat assembleDebug
```

## Données locales et partage

Les budgets, les voyages personnels et les photos de galerie sont conservés
sur l’appareil. Le programme publié est partagé entre les membres du voyage.
Les photos choisies dans la galerie restent visibles sur l’appareil qui les
contient.

La carte mondiale des pays visités fonctionne hors ligne. La connexion, la
synchronisation du programme et le fond de carte détaillé nécessitent un accès
Internet. Android peut livrer un rappel après l’heure prévue.

## Crédits cartographiques

La carte détaillée utilise [OpenFreeMap](https://openfreemap.org/) avec
des données [OpenStreetMap](https://www.openstreetmap.org/copyright).
Les frontières de la carte mondiale sont issues de [Natural Earth](https://www.naturalearthdata.com/).
