# Journal de développement avec l’IA — TripPocket

Outil : ChatGPT avec Codex. Version exacte du modèle non relevée.

## 25 novembre 2026 — Création d’un voyage et persistance

- Demande : créer un formulaire de voyage, valider les dates et le budget,
  puis conserver les voyages après fermeture.
- Choix retenu : Compose pour le formulaire et Room pour les données.
  Le budget est enregistré en centimes pour conserver un montant exact.
- Correction : Kotlin ne reconnaissait pas `it.isSpaceChar()`. J’ai retiré
  cet appel et gardé la normalisation avec `it.isWhitespace()`.
- Vérification : le voyage Paris réapparaissait après redémarrage.

## 29 novembre 2026 — Traduction de l’application

- Demande : traduire les écrans et formater les dates dans la langue choisie.
- Choix retenu : utiliser les ressources Android françaises et anglaises
  pour centraliser les libellés.
- Correction : il manquait l’import `java.time.format.FormatStyle` dans
  `TripProgram.kt`. J’ai suivi le message dans Build Output et ajouté l’import.
- Vérification : l’application a recompilé et le programme s’est ouvert.

## 30 novembre 2026 — Programme partagé

- Demande : permettre à un ami d’accepter une invitation et de modifier
  le même programme que le propriétaire.
- Choix retenu : partager les activités avec Firestore et conserver les
  budgets et les photos de galerie sur l’appareil.
- Correction : les premières règles Firestore échouaient près de `exists`.
  J’ai repris le bloc de règles, puis retesté l’acceptation.
- Vérification : une activité modifiée depuis le compte invité était
  visible depuis le compte propriétaire.

## Bilan réflexif

L’IA m’a surtout fait gagner du temps pour relier les écrans Compose à
Room et pour construire progressivement les formulaires. L’erreur sur
`FormatStyle` m’a montré qu’il fallait lire le message de compilation et
vérifier le code même quand la modification semblait simple. Lors d’un
prochain projet, je testerais chaque changement avant d’en enchaîner un
autre et je ferais des commits plus réguliers. Pour une fonctionnalité
partagée, je préparerais dès le départ deux comptes de test.
