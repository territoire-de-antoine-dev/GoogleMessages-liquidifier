# Prisme Messages

Module LSPosed expérimental pour Google Messages. La v0.2.1 applique un habillage original en verre bleuté aux surfaces Android reconnues. L’en-tête, les lignes de la liste, la barre de saisie et le sélecteur de réactions utilisent leurs contrôles d’origine. Le module applique aussi un bleu cobalt aux bulles RCS sortantes.

Le module conserve les fonds de conversation, les actions et les contrôles d’origine. Lorsque Google Messages expose le fond sous forme d’image Android native reconnue, le matériau lit directement sa texture et la déforme près des bords sur le GPU. Les autres surfaces utilisent des dégradés, sans capture d’écran, flou ni animation continue. Le module consulte uniquement les types de styles intégrés pour préserver les liens et la mise en forme des messages.

## Installation

1. Dans **Actions**, ouvrir une exécution réussie de **APK Prisme Messages** et télécharger l’artefact **Prisme-Messages-APK**.
2. Extraire et installer `Prisme-Messages.apk` sur un téléphone où LSPosed est déjà opérationnel.
3. Activer **Prisme Messages** dans LSPosed et sélectionner uniquement **Google Messages**.
4. Forcer l’arrêt de Google Messages, puis le rouvrir.

Pour revenir à l’affichage standard, désactiver le module et relancer Google Messages après un arrêt forcé. L’APK de test est signé par la CI avec une clé de débogage qui peut changer d’une exécution à l’autre. Si Android refuse une mise à jour pour cette raison, réinstaller le module seul.

## Compatibilité

Les variantes Samsung `329729900` et `329729910` sont ciblées par un profil Compose. Le module confirme les propriétés exactes de la palette au lancement avant de modifier les couleurs des bulles RCS. La palette d’origine s’applique si la classe diffère. Pour les fils natifs plus anciens, la détection utilise le libellé RCS du champ dans la conversation en cours.

Les lignes commençant par `Prisme Samsung` ou `Prisme 329729910` dans le journal LSPosed indiquent les surfaces identifiées et le résultat de la validation de la palette. Elles ne contiennent ni noms de contacts, ni texte de conversation, ni images.

Pour valider sur un appareil, ouvrir une conversation RCS avec un fond personnalisé, puis une conversation SMS/MMS. Vérifier les bulles, le fond, les liens, l’envoi, les réactions et le clavier en modes clair et sombre. La mesure de la consommation et la compatibilité dépendent de la version de Google Messages et de l’appareil.

Sources techniques · [Liquid Glass, WWDC25](https://developer.apple.com/videos/play/wwdc2025/219/) · [Shaders Android](https://developer.android.com/reference/android/graphics/RuntimeShader) · [API Xposed](https://github.com/rovo89/XposedBridge/wiki/Using-the-Xposed-Framework-API) · [Indicateurs RCS de Google](https://support.google.com/messages/answer/9592174?hl=fr)
