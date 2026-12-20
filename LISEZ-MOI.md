# UrielOS — interface style iOS pour Android (léger)

Écran d'accueil, Réglages, centre de contrôle, notifications et écran de verrouillage
qui ressemblent à iOS. Pensé pour un petit processeur (Redmi A7 Pro) :
pas de flou, pas de bibliothèque lourde, chaque icône est dessinée une seule fois.

Les icônes sont dessinées en code (formes, dégradés). Aucun logo ni fichier d'Apple n'est utilisé.

## 1. Fabriquer l'APK (gratuit, sans PC puissant)

1. Crée un compte sur github.com puis un nouveau dépôt « UrielOS » (privé, si tu veux).
2. Envoie tout le contenu de ce dossier dans le dépôt
   (bouton « Add file » > « Upload files »). Le dossier caché `.github` doit y être aussi.
3. Onglet **Actions** > « Build APK » > **Run workflow**. Compte 5 à 10 minutes.
4. Ouvre l'exécution terminée, en bas **Artifacts** > `UrielOS-apk`. Télécharge le zip, ouvre-le : tu y trouves `app-debug.apk`.
5. Si la compilation affiche une erreur, copie le message rouge et envoie-le-moi, je corrige.

(Autre méthode : Android Studio sur PC, « Open » ce dossier, puis Build > Build APK.)

## 2. Installer

1. Mets l'APK sur le téléphone et ouvre-le (autorise « Installer des apps inconnues »).
2. Appuie sur le bouton Accueil : choisis **UrielOS** puis **Toujours**.
   (Sinon : Réglages Android > Applications > Applications par défaut > Application d'accueil.)

## 3. Autorisations à donner (une seule fois)

Dans l'app **Réglages** d'UrielOS :
- **Notifications** > Afficher dans UrielOS : pour voir les notifications dans le panneau.
- **Centre de contrôle** : « Modifier les réglages système » (luminosité, rotation) et Ne pas déranger.
- **Écran de verrouillage** : affichage par-dessus les autres apps, et sur Xiaomi
  « Démarrage automatique », « Fenêtres pop-up en arrière-plan », batterie « Aucune restriction ».

## 4. Utilisation

- Glisser vers le bas depuis le **haut à droite** : centre de contrôle.
- Glisser vers le bas depuis le **haut à gauche ou au milieu** : notifications.
- Glisser vers le bas au milieu de l'écran, ou toucher « Recherche » : recherche d'apps.
- Appui long sur une icône : informations ou désinstaller.
- Réglages > Écran d'accueil : icônes iOS oui/non, noms, nombre de colonnes et de lignes.
- Réglages > Affichage : mode clair ou sombre.
- Réglages > « Tous les réglages Android » : les vrais réglages du téléphone.

## 5. Ce qu'Android ne permet pas (limites honnêtes)

- Le Wi-Fi, le Bluetooth et le mode avion ne peuvent pas être activés d'un seul toucher par une app :
  ces boutons ouvrent le panneau Android. La lampe torche, le volume, la luminosité et la rotation marchent directement.
- La barre d'état en haut (heure, batterie) reste celle d'Android.
- L'écran de verrouillage s'affiche par-dessus celui d'Android. Il ne le remplace pas : le code PIN et l'empreinte restent gérés par Android.
- Les icônes des apps sans équivalent (WhatsApp, Facebook...) gardent leur vrai dessin, mis dans un carré arrondi.

## 6. Pour aller plus loin

Mode « édition » avec déplacement d'icônes, dossiers, widgets, animations d'ouverture plus fines,
barre d'état personnalisée, thèmes d'icônes.

## Structure

```
app/src/main/java/app/urielos/
  LauncherActivity   écran d'accueil, dock, recherche, gestes
  ControlCenter      centre de contrôle
  LockPanel          heure + notifications (verrouillage et panneau)
  LockActivity/Service/BootReceiver   écran de verrouillage
  NotifListener      lecture des notifications
  SettingsActivity   app Réglages
  Icons              toutes les icônes dessinées en code
  Views, Ui, Prefs, Torch   petites aides
```
