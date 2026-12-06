# Prisme Messages

Module LSPosed expérimental pour Google Messages. Le module applique un même matériau à l’en-tête, à la barre de saisie, au micro, à l’envoi et aux puces de suggestions qu’il reconnaît. Les boutons et les gestes restent natifs. Le module applique aussi un bleu cobalt aux bulles RCS sortantes reconnues.

Le module conserve les fonds de conversation, les actions et les contrôles d’origine. La version Compose utilise un fond translucide et un reflet périphérique dans la forme de chaque commande. Lorsque Google Messages expose le fond sous forme d’image Android native reconnue, le matériau peut aussi déformer sa texture près des bords sur le GPU. Le rendu fonctionne sans capture d’écran, flou ni animation continue.

## Installation

1. Dans **Actions**, ouvrir une exécution réussie de **APK Prisme Messages** et télécharger l’artefact **Prisme-Messages-APK**.
2. Extraire et installer `Prisme-Messages.apk` sur un téléphone où LSPosed est déjà opérationnel.
3. Activer **Prisme Messages** dans LSPosed et sélectionner uniquement **Google Messages**.
4. Forcer l’arrêt de Google Messages, puis le rouvrir.

Pour revenir à l’affichage standard, désactiver le module et relancer Google Messages après un arrêt forcé. L’APK de test est signé par la CI avec une clé de débogage qui peut changer d’une exécution à l’autre. Si Android refuse une mise à jour pour cette raison, réinstaller le module seul.

## Compatibilité

Les variantes Samsung `329729900` et `329729910` sont ciblées par un profil Compose. Le module vérifie les signatures des composants et effectue un essai du matériau avant de modifier leur rendu. Les composants qui ne correspondent pas gardent leur apparence habituelle. Pour les fils natifs plus anciens, la détection RCS utilise le libellé du champ de saisie.

La v0.3.1 journalise le chargement du module, la version de Google Messages réellement chargée, les composants identifiés et les éventuels points d’intégration manquants. Forcer l’arrêt de Google Messages, ouvrir un fil puis filtrer le journal LSPosed sur `Prisme`. Ces lignes ne contiennent ni noms de contacts, ni texte de conversation, ni images.

Pour valider sur un appareil, ouvrir une conversation RCS avec un fond personnalisé, puis une conversation SMS/MMS. Vérifier les bulles, le fond, les liens, l’envoi, les réactions et le clavier en modes clair et sombre. La mesure de la consommation et la compatibilité dépendent de la version de Google Messages et de l’appareil.

Sources techniques · [Liquid Glass, WWDC25](https://developer.apple.com/videos/play/wwdc2025/219/) · [Shaders Android](https://developer.android.com/reference/android/graphics/RuntimeShader) · [API Xposed](https://github.com/rovo89/XposedBridge/wiki/Using-the-Xposed-Framework-API) · [Indicateurs RCS de Google](https://support.google.com/messages/answer/9592174?hl=fr)
