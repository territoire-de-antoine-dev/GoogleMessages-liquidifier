# Prisme Messages

Module LSPosed expérimental pour Google Messages. Il ajoute des reflets statiques aux surfaces Android reconnues et teinte en bleu les bulles de texte sortantes reconnues lorsque le champ de saisie affiche le libellé RCS en français ou en anglais.

Les reflets sont dessinés par-dessus les surfaces existantes. Le module ne remplace ni les fonds de conversation ni le thème de Google Messages. Il ne consulte pas le texte des messages, la base de données ou les contacts. Le dessin ne capture pas le fond d’écran et n'utilise ni flou en temps réel ni animation continue.

## Installation

1. Dans **Actions**, ouvrir une exécution réussie de **APK Prisme Messages** et télécharger l’artefact **Prisme-Messages-APK**.
2. Extraire et installer `Prisme-Messages.apk` sur un téléphone où LSPosed est déjà opérationnel.
3. Activer **Prisme Messages** dans LSPosed et sélectionner uniquement **Google Messages**.
4. Forcer l’arrêt de Google Messages, puis le rouvrir.

Pour revenir à l’affichage standard, désactiver le module et relancer Google Messages après un arrêt forcé. L’APK de test est signé par la CI avec une clé de débogage qui peut changer d’une exécution à l’autre. Si Android refuse une mise à jour pour cette raison, réinstaller le module seul.

## Compatibilité

Le module cible les vues Android natives identifiables dans Google Messages. Certaines variantes utilisent Jetpack Compose pour le fil. Le champ de saisie et les surfaces natives peuvent alors être habillés, tandis que les bulles peuvent conserver leurs couleurs d’origine. La détection utilise le libellé RCS affiché pour la conversation en cours, sans identifier le protocole de chaque message dans l’historique.

Pour valider sur un appareil, ouvrir une conversation RCS avec un fond personnalisé, puis une conversation SMS/MMS. Vérifier les bulles, le fond, les liens, l’envoi, les réactions et le clavier en modes clair et sombre. La mesure de la consommation et la compatibilité dépendent de la version de Google Messages et de l’appareil.

Sources techniques · [API Xposed](https://github.com/rovo89/XposedBridge/wiki/Using-the-Xposed-Framework-API) · [Indicateurs RCS de Google](https://support.google.com/messages/answer/9592174?hl=fr) · [Personnalisation des conversations](https://support.google.com/messages/answer/14790371?hl=fr)
