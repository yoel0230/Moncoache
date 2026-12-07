# MonCoach

Application Android d'entraînement (Kotlin / Jetpack Compose), entièrement hors ligne.

- Programmes personnalisés selon objectif, niveau et équipement (salle ou sans matériel)
- Bibliothèque de 76 exercices avec animations (GIFs dans `app/src/main/assets/exercices/`)
- Suivi des séries, répétitions et charges, minuteur de repos et par exercice
- Notification « Repos terminé » quand l'app n'est plus à l'écran (permission de notification demandée au premier démarrage de séance, Android 13+)
- Profils multiples, dont un mode Junior (moins de 14 ans)
- Reprise de séance : une séance interrompue (pause, appel, arrêt du processus) se reprend depuis l'Accueil ; le X demande confirmation
- Moteur de progression : double progression, 1RM estimé (Epley), périodisation 4 semaines

Package : `com.leoy.moncoach` — version 4.3.2 (versionCode 16).
Polices embarquées : Space Grotesk et Inter (`app/src/main/res/font/`, crédits dans `app/src/main/assets/credits-polices.txt`).
