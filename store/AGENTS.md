# Consignes de développement de TripPocket

## Structure du projet

Le projet Android se trouve dans `TripPocket/`. Sa racine Gradle contient
`settings.gradle.kts` et `gradlew.bat`. Le module Android se trouve dans
`TripPocket/app/`. Les documents de remise sont à la racine du dépôt.

## Architecture

- Développer l’interface en Kotlin avec Jetpack Compose.
- Utiliser Navigation Compose pour les changements d’écran.
- Réutiliser les ViewModels pour gérer l’état de l’interface et les repositories
  pour accéder aux données. Les écrans personnels utilisent Room.
- Utiliser Firebase Authentication pour identifier les comptes et Cloud
  Firestore pour les invitations et les activités du programme partagé.

## Règles à respecter

- Ajouter une migration Room pour chaque modification du schéma et vérifier
  que les voyages existants restent accessibles après mise à jour.
- Préserver la séparation des voyages, budgets et rappels des comptes.
- Vérifier les règles Firestore quand le partage change. Tester avec un
  propriétaire et un invité.
- Ajouter les libellés, descriptions d’accessibilité et messages d’erreur
  dans les ressources françaises et anglaises.
- Conserver les montants en centimes dans les données. Garder les dates
  compatibles avec le stockage existant et les formater selon la langue
  à l’affichage.
- Ne pas commiter de mot de passe, de clé privée, de fichier de signature
  ni de fichier `local.properties`.

## Vérification

Depuis `TripPocket/`, compiler avec `.\gradlew.bat :app:assembleDebug` sous
Windows. Tester sur l’émulateur le parcours concerné. Pour une modification
de Room, tester aussi avec des données existantes. Pour une modification
du partage, vérifier le résultat depuis deux comptes.
