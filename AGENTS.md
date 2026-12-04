# Consignes de développement — TripPocket

Le projet Android se trouve dans `TripPocket/`. Le module Android se trouve
dans `TripPocket/app/`. Les documents de remise sont à la racine du dépôt.

## Architecture et conventions

- Utiliser Kotlin et Jetpack Compose pour l’interface, et Navigation Compose
  pour les écrans.
- Garder l’état de l’écran dans le ViewModel et passer par le repository
  et les DAO pour accéder aux données locales Room.
- Utiliser Firebase Authentication pour la connexion et Firestore pour
  les invitations et les activités partagées.
- Préserver la séparation des voyages, budgets et rappels entre les comptes.
- Ajouter une migration pour chaque changement de schéma Room.
- Ajouter les textes de l’interface dans les ressources françaises et anglaises.
- Stocker les montants en centimes et formater les dates selon la langue affichée.
- Garder les mots de passe, clés privées, fichiers de signature et
  `local.properties` hors du dépôt.

## Vérification

Depuis `TripPocket/`, compiler avec `.\gradlew.bat :app:assembleDebug` sous
Windows. Tester le parcours modifié sur l’émulateur. Pour Room, vérifier
que les données existantes survivent à la mise à jour. Pour le partage,
tester avec un compte propriétaire et un compte invité.
