# Prisme Messages

Module LSPosed expérimental pour Google Messages. La v0.2 applique un habillage original en verre bleuté aux surfaces Android reconnues. Les fonds des barres, de la saisie et des menus reconnus sont redessinés, ainsi que les bulles de texte natives identifiables. Les bulles sortantes reconnues deviennent bleu cobalt lorsque le champ de saisie affiche le libellé RCS en français ou en anglais.

Le module conserve les fonds de conversation, les actions et les contrôles d’origine. Lorsque Google Messages expose le fond sous forme d’image Android native reconnue, le matériau lit directement sa texture et la déforme près des bords sur le GPU. Les autres surfaces utilisent des dégradés, sans capture d’écran, flou ni animation continue. Le module consulte uniquement les types de styles intégrés pour préserver les liens et la mise en forme des messages.

## Installation

1. Dans **Actions**, ouvrir une exécution réussie de **APK Prisme Messages** et télécharger l’artefact **Prisme-Messages-APK**.
2. Extraire et installer `Prisme-Messages.apk` sur un téléphone où LSPosed est déjà opérationnel.
3. Activer **Prisme Messages** dans LSPosed et sélectionner uniquement **Google Messages**.
4. Forcer l’arrêt de Google Messages, puis le rouvrir.

Pour revenir à l’affichage standard, désactiver le module et relancer Google Messages après un arrêt forcé. L’APK de test est signé par la CI avec une clé de débogage qui peut changer d’une exécution à l’autre. Si Android refuse une mise à jour pour cette raison, réinstaller le module seul.

## Compatibilité

Le module cible les vues Android natives identifiables dans Google Messages. Certaines variantes utilisent Jetpack Compose pour le fil. Le champ de saisie et les surfaces natives peuvent alors être habillés, tandis que les bulles peuvent conserver leurs couleurs d’origine. La détection utilise le libellé RCS affiché pour la conversation en cours, sans identifier le protocole de chaque message dans l’historique.

Sur la bêta Samsung `329729910`, les lignes `Prisme 329729910` du journal LSPosed contiennent les types et identifiants techniques des surfaces reconnues. Elles ne contiennent ni noms de contacts, ni texte de conversation, ni images.

Pour valider sur un appareil, ouvrir une conversation RCS avec un fond personnalisé, puis une conversation SMS/MMS. Vérifier les bulles, le fond, les liens, l’envoi, les réactions et le clavier en modes clair et sombre. La mesure de la consommation et la compatibilité dépendent de la version de Google Messages et de l’appareil.

Sources techniques · [Liquid Glass, WWDC25](https://developer.apple.com/videos/play/wwdc2025/219/) · [Shaders Android](https://developer.android.com/reference/android/graphics/RuntimeShader) · [API Xposed](https://github.com/rovo89/XposedBridge/wiki/Using-the-Xposed-Framework-API) · [Indicateurs RCS de Google](https://support.google.com/messages/answer/9592174?hl=fr)
