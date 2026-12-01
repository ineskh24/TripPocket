# Politique de confidentialité de TripPocket

Dernière mise à jour : 1er décembre 2026.

## Compte et profil

TripPocket utilise Firebase Authentication pour la connexion par adresse
e-mail et mot de passe ou avec un compte Google. Le nom de profil est
enregistré dans Firebase. Le numéro de téléphone est facultatif. Il est
enregistré sur l’appareil et associé au compte connecté.

## Voyages et photos

Les voyages personnels, activités, dépenses, budgets et lieux enregistrés
sont conservés dans une base locale sur l’appareil. Lorsque vous choisissez
une photo de couverture ou d’activité, TripPocket conserve une référence
à l’image pour l’afficher. Les photos choisies dans la galerie restent
sur votre appareil dans cette version.

## Programme partagé

Si vous invitez un ami à un voyage, Cloud Firestore conserve l’invitation
et les informations nécessaires pour gérer l’accès au programme partagé.
Une fois le programme publié, les membres autorisés peuvent consulter et
modifier les activités partagées, dont leurs titres, dates, heures, adresses
et coordonnées. Les budgets personnels et les photos de galerie ne sont
pas inclus dans ce partage.

## Localisation, recherche d’adresses et cartes

TripPocket demande l’autorisation de localisation quand vous utilisez
« Ma position ». Si vous enregistrez cette position, ses coordonnées sont
conservées avec le lieu dans votre voyage.

Une recherche d’adresse peut transmettre le texte saisi et la destination
au service Photon pour trouver des coordonnées. La carte détaillée charge
son fond depuis OpenFreeMap. Lorsque vous choisissez « Voir sur Maps »,
TripPocket transmet l’adresse recherchée ou les coordonnées à l’application
de cartographie ou au navigateur qui ouvre le lien. Ces services appliquent
leurs propres règles de confidentialité.

## Notifications

TripPocket utilise Android pour planifier les rappels d’activité que vous
demandez. Vous pouvez désactiver les notifications dans les paramètres
de votre appareil.

## Suppression des données

Vous pouvez effacer les données locales de TripPocket depuis les paramètres
Android de l’application, dans la section Stockage. Cette action efface
les données de TripPocket sur cet appareil.

La déconnexion ferme votre session. Le compte Firebase et les données de
partage enregistrées dans Firestore restent conservés côté service. Leur
suppression nécessite une intervention côté Firebase.
