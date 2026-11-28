# Journal des modifications

## 2026.10.0 (prochaine publication)

### Nouveauté

- Première version de Sillage, lecteur de musique hors ligne dérivé de Gramophone.
- Aléatoire perpétuel : au premier lancement, tous vos morceaux sont mis en file d'attente en ordre aléatoire. La liste est conservée d'un lancement à l'autre ; quand son dernier morceau commence, elle est refaite à partir de toute la bibliothèque (nouveaux fichiers, morceaux effacés et dossiers exclus pris en compte). Le menu « Nouvelle liste aléatoire » la refait à la demande.
- Effacement auto : chaque morceau passé avant une durée réglable (1 minute par défaut, de 30 secondes à 4 minutes) gagne un point, chaque écoute complète en retire un. Au-delà d'un seuil réglable (3 par défaut), Sillage vous propose de l'effacer, sauf si le morceau est en favori. Réglages > Effacement auto : effacement sans proposition, liste des morceaux à effacer, liste des morceaux à score positif (remise à zéro morceau par morceau ou liste entière) et remise à zéro de tous les scores.
- Effacement auto : le score d'un morceau s'affiche dans ses propriétés, avec un bouton pour le remettre à zéro. Une notification vous prévient chaque fois que dix morceaux de plus sont à effacer (10, 20, 30…), jamais pendant que vous utilisez Android Auto.
- Effacement auto : dans les listes « À effacer » et « Score positif », touchez un morceau pour l'écouter tout de suite (votre file d'attente est gardée). Pour effacer, cochez les morceaux (« Tout sélectionner », « Tout désélectionner ») puis touchez « Effacer la sélection » : une fenêtre récapitule les morceaux avant l'effacement. Les autres morceaux restent dans la liste.
- Titres et artistes : ceux enregistrés dans le fichier sont affichés en priorité. Sans titre, Sillage affiche le nom du fichier ; sans artiste, le nom du dossier qui contient le morceau.
- Android Auto : les lettres accentuées des titres, artistes, albums et dossiers s'affichent correctement.
- Rapport de plantage : un bouton ouvre un ticket GitHub pré-rempli sur le dépôt de Sillage, le journal complet est copié pour être collé.
- Android Auto : le premier onglet, « Auto », contient la « Liste aléatoire » ; la toucher lance toute la bibliothèque en aléatoire perpétuel. Réglage Comportement > « Lancer la liste aléatoire par défaut » : elle démarre dès l'ouverture de l'onglet Auto si rien n'est en lecture.
- Liste aléatoire : un morceau joué ou passé sort de la liste ; quand il n'en reste qu'un, la liste est refaite à partir de toute la bibliothèque.
- Dossier racine : Paramètres > Comportement > Dossiers de musique > Dossiers racines limite la bibliothèque à un dossier et à tous ses sous-dossiers.

### Modification

- Une erreur de lecture n'arrête plus la musique (« source error » sous Android Auto) : un fichier introuvable ou illisible est retiré de la file d'attente et le morceau suivant démarre sans message ; après plusieurs erreurs d'affilée, la liste aléatoire est refaite à partir de la bibliothèque.
- Android Auto : chaque connexion (application cliente, demande reçue, réponse, autorisation d'accès à la musique) est notée dans un journal conservé sur le téléphone et joint à l'export du journal (Paramètres > Expérimental). Une bibliothèque pas encore prête ne laisse plus Android Auto en attente sans fin.

- Icônes colorées (Fluent Color de Microsoft, licence MIT, voir `NOTICE-icones.md`) pour les réglages, le dossier, les avertissements, le cœur plein, etc. ; les commandes de lecture gardent leur dessin.
- Nouvelle allure : couleurs fixes bleues et violettes reprises du logo (au lieu des couleurs tirées du fond d'écran), coins peu arrondis, sans ombres. Les couleurs du lecteur ne suivent plus la jaquette par défaut (réglage « Lecteur » pour les rétablir).
- Nouvelle icône : le logo de Frank (icône adaptative, monochrome, petite icône de notification et d'Android Auto, boîte « À propos »).
- Nouveau nom et nouvelle icône ; plus aucune mention de Gramophone dans l'application, hors la page « À propos » qui indique l'origine du projet.
- Application entièrement traduite en français.
- Le menu « Tout jouer aléatoirement » devient « Nouvelle liste aléatoire » ; le raccourci « tout en aléatoire » du lanceur fait de même.
