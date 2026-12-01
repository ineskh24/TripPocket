# Journal de développement avec l’IA — TripPocket

Outil utilisé : ChatGPT avec Codex. La version exacte du modèle n’a pas été
relevée pendant les séances.

## 25 novembre 2026 — Premier parcours et sauvegarde des voyages

- **Demande.** Construire progressivement le formulaire de création de voyage,
  valider les dates et le budget, puis enregistrer les voyages avec Room.
- **Ce que j’ai retenu.** Le formulaire Compose, le stockage du budget en
  centimes et le passage par un ViewModel et un repository.
- **Erreur et correction.** Une version du code utilisait `it.isSpaceChar()`,
  que Kotlin ne reconnaissait pas. J’ai repéré l’erreur dans Build Output et
  remplacé ce test par `it.isWhitespace()`.
- **Vérification.** J’ai relancé l’application et vérifié que le voyage Paris
  réapparaissait après fermeture.

## 27 novembre 2026 — Connexion et séparation des comptes

- **Demande.** Ajouter une vraie connexion par e-mail et avec Google en
  utilisant Firebase.
- **Ce que j’ai retenu.** Firebase Authentication identifie le compte, et
  les données personnelles sont stockées dans une base Room par compte
  sur l’appareil.
- **Erreur et correction.** Le plugin Google Services avait été déclaré
  deux fois dans le fichier Gradle du module `app`. J’ai gardé la version
  du plugin dans le fichier racine et une seule application du plugin dans
  le module.
- **Vérification.** J’ai testé les deux modes de connexion et la séparation
  des voyages en passant d’un compte à l’autre.

## 29 novembre 2026 — Traduction et interface du programme

- **Demande.** Traduire l’application et rendre les actions d’une activité
  accessibles en touchant sa carte.
- **Ce que j’ai retenu.** Les ressources françaises et anglaises pour les
  textes, ainsi que l’ouverture des actions depuis la carte d’activité.
- **Erreurs et corrections.** Le code traduit utilisait `FormatStyle`
  sans l’importer dans `TripProgram.kt`. J’ai ajouté l’import.
  Pendant l’intégration des cartes cliquables, deux appels `Card(`
  se sont retrouvés imbriqués par erreur. J’ai remplacé la fonction
  concernée par une version avec une seule carte cliquable.
- **Vérification.** J’ai relancé l’application et ouvert les actions en
  touchant une activité. J’ai également vérifié le changement de langue.

## 30 novembre 2026 — Programme partagé entre deux comptes

- **Demande.** Permettre à un ami d’accepter une invitation, de retrouver
  le voyage sur son accueil et de modifier le programme avec le propriétaire.
- **Ce que j’ai retenu.** Les invitations et les activités communes dans
  Firestore, avec des règles qui réservent l’accès aux personnes autorisées.
- **Erreur et correction.** La première modification des règles a déclenché
  une erreur de syntaxe près de `exists`. J’ai remis un bloc complet de
  règles, puis j’ai vérifié l’acceptation.
- **Vérification.** Avec le compte invité, j’ai modifié une activité du
  programme partagé. Avec le compte propriétaire, j’ai retrouvé le
  changement. Les photos de galerie et le budget personnel sont restés
  sur l’appareil.

## Bilan réflexif

L’IA m’a surtout fait gagner du temps au début, quand j’ai dû relier
l’interface Compose, la navigation et la sauvegarde avec Room. Pouvoir
tester un écran à la fois m’a aidé à comprendre le trajet des données.
Par exemple, quand je modifie le budget, le formulaire envoie le montant
au ViewModel, le repository l’enregistre dans Room, puis l’écran affiche
la nouvelle valeur.

L’IA m’a aussi donné du code qui demandait des corrections. Lors de la
traduction, l’import `FormatStyle` manquait et j’ai dû lire le message
de compilation pour trouver ce qui bloquait. Les instructions qui
demandaient de modifier plusieurs petits blocs dans un même fichier
m’ont parfois fait mélanger les fonctions ou les accolades. À ces
moments-là, repartir d’une fonction complète et tester tout de suite
était plus simple.

Pour un prochain projet, je testerais chaque changement avant d’en
enchaîner plusieurs. Je garderais aussi des commits plus réguliers
pour retrouver facilement les versions qui fonctionnent. Pour un ajout
comme le partage entre amis, je définirais d’abord ce qui reste sur le
téléphone et ce qui part dans le cloud. Ensuite, je préparerais dès le
début deux comptes de test pour vérifier l’accès et les modifications
des deux côtés.
