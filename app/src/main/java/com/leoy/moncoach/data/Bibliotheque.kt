package com.leoy.moncoach.data

/**
 * Liste d'exclusion JUNIOR explicite (v3.0) : composés lourds à la barre et machine
 * lourde. Un profil de moins de 14 ans ne les reçoit JAMAIS dans son programme ;
 * l'équivalent sûr du même groupe (souvent le `remplacementId`) prend la place.
 */
private val IDS_JUNIOR_INTERDITS = setOf(
    "squat-barre",           // squat à la barre
    "dev-couche-barre",      // développé couché à la barre
    "rowing-barre",          // rowing barre penché
    "dev-militaire-barre",   // développé militaire à la barre
    "curl-barre",            // curl à la barre
    "barre-front",           // barre au front (barre au-dessus du visage)
    "presse-jambes",         // presse à jambes (machine lourde)
    "souleve-roumain-barre", // soulevé roumain à la barre (charnière lourde)
    "good-morning",          // good morning à la barre (charge axiale dos)
    "hip-thrust"             // hip thrust barre/charge lourde sur les hanches
)

private fun ex(
    id: String, nom: String, groupe: Groupe, besoin: Besoin, compose: Boolean,
    pattern: AnimationPattern,
    remplacementId: String, vararg etapes: String,
    aDuree: Boolean = false, intervalles: Boolean = false
) = Exercice(id, nom, groupe, besoin, compose, pattern, etapes.toList(), remplacementId,
    juniorInterdit = id in IDS_JUNIOR_INTERDITS, aDuree = aDuree, intervalles = intervalles)

/**
 * v4.0 — exercice SANS GIF réel disponible dans le dataset : on utilise un
 * patron d'animation schématique (AnimationExercice) et l'UI le signale par un
 * badge « Schéma ». On n'associe JAMAIS le GIF d'un autre mouvement.
 */
private fun exs(
    id: String, nom: String, groupe: Groupe, besoin: Besoin, compose: Boolean,
    pattern: AnimationPattern,
    remplacementId: String, vararg etapes: String,
    aDuree: Boolean = false, intervalles: Boolean = false
) = Exercice(id, nom, groupe, besoin, compose, pattern, etapes.toList(), remplacementId,
    juniorInterdit = id in IDS_JUNIOR_INTERDITS, aDuree = aDuree, intervalles = intervalles, gifReel = false)

/** Bibliothèque intégrée : 71 exercices avec animation réelle (67 GIF + 3 animations photo 2 positions
 *  free-exercise-db en v4.2.3, +1 GIF hasaneyldrm retrouvé) ; 5 restent en schéma (voir exs). */
object Bibliotheque {
    val exercices: List<Exercice> = listOf(
        // ---- Pectoraux ----
        ex("dev-couche-barre", "Développé couché à la barre", Groupe.PECTORAUX, Besoin.SALLE, true, AnimationPattern.PUSH_HORIZONTAL, "dev-couche-halteres",
            "Allonge-toi, pieds au sol, omoplates serrées.", "Descends la barre au milieu de la poitrine, coudes à 45°.", "Pousse en expirant sans décoller les fesses.", "Verrouille en haut, contrôle la descente."),
        ex("dev-couche-halteres", "Développé couché aux haltères", Groupe.PECTORAUX, Besoin.HALTERES, true, AnimationPattern.PUSH_HORIZONTAL, "pompes",
            "Allonge-toi avec un haltère dans chaque main.", "Descends les haltères de chaque côté de la poitrine.", "Pousse en rapprochant légèrement les haltères en haut.", "Garde les poignets droits."),
        ex("dev-incline-halteres", "Développé incliné aux haltères", Groupe.PECTORAUX, Besoin.HALTERES, true, AnimationPattern.PUSH_HORIZONTAL, "dev-couche-halteres",
            "Banc incliné à 30-45°, haltères au niveau des épaules.", "Pousse vers le haut et légèrement vers l'intérieur.", "Descends lentement jusqu'à sentir l'étirement.", "Ne cambre pas excessivement le dos."),
        ex("pompes", "Pompes", Groupe.PECTORAUX, Besoin.CORPS, true, AnimationPattern.PUSH_HORIZONTAL, "pompes-genoux",
            "Mains sous les épaules, corps gainé en ligne droite.", "Descends en gardant les coudes à 45° du corps.", "Poitrine à quelques centimètres du sol.", "Pousse fort en expirant."),
        ex("pompes-genoux", "Pompes sur les genoux", Groupe.PECTORAUX, Besoin.CORPS, false, AnimationPattern.PUSH_HORIZONTAL, "pompes-mur",
            "Genoux au sol, mains sous les épaules.", "Corps droit des genoux à la tête.", "Descends la poitrine vers le sol.", "Pousse jusqu'à tendre les bras."),
        ex("pompes-mur", "Pompes au mur", Groupe.PECTORAUX, Besoin.CORPS, false, AnimationPattern.PUSH_HORIZONTAL, "pompes-genoux",
            "Mains au mur, à hauteur d'épaules, pieds reculés.", "Descends le buste vers le mur, corps gainé.", "Pousse pour revenir.", "Recule les pieds pour plus de difficulté."),
        ex("ecarte-halteres", "Écarté aux haltères", Groupe.PECTORAUX, Besoin.HALTERES, false, AnimationPattern.FLY, "dev-couche-halteres",
            "Allongé, haltères au-dessus de la poitrine, coudes légèrement fléchis.", "Ouvre les bras en arc de cercle.", "Descends jusqu'à l'étirement, sans forcer l'épaule.", "Referme en contractant les pectoraux."),
        ex("dips", "Dips entre deux chaises", Groupe.PECTORAUX, Besoin.CORPS, true, AnimationPattern.DIP, "pompes",
            "Mains sur une chaise derrière toi, l'autre chaise sous les talons.", "Descends en fléchissant les coudes, buste légèrement penché.", "Descends jusqu'à 90° aux coudes.", "Pousse jusqu'à tendre les bras."),
        // ---- Dos ----
        // v3.1 : les tractions sont rattachées à l'équipement BARRE_FIXE (elles
        // existaient déjà — pas de doublon). Une salle complète inclut la barre.
        ex("tractions", "Tractions à la barre fixe", Groupe.DOS, Besoin.BARRE_FIXE, true, AnimationPattern.PULL_VERTICAL, "rowing-halteres",
            "Prise pronation, mains un peu plus larges que les épaules.", "Pars bras tendus, omoplates engagées.", "Tire la poitrine vers la barre.", "Descends lentement, sans balancer."),
        ex("chin-up", "Traction en supination (chin-up)", Groupe.DOS, Besoin.BARRE_FIXE, true, AnimationPattern.PULL_VERTICAL, "tractions",
            "Prise supination (paumes vers toi), mains largeur d'épaules.", "Pars bras tendus, gainage serré.", "Tire le menton au-dessus de la barre en gardant les coudes près du corps.", "Descends lentement jusqu'à tendre les bras."),
        ex("traction-negative", "Traction négative (descente lente)", Groupe.DOS, Besoin.BARRE_FIXE, true, AnimationPattern.PULL_VERTICAL, "chin-up",
            "Monte en position haute (aide-toi d'une chaise ou d'un petit saut), menton au-dessus de la barre.", "Descends le plus lentement possible (vise 3 à 5 secondes).", "Garde le corps gainé, sans balancer.", "Une fois en bas, remonte et recommence. Idéal pour apprendre la traction !"),
        ex("suspension-barre", "Suspension à la barre", Groupe.DOS, Besoin.BARRE_FIXE, false, AnimationPattern.PULL_VERTICAL, "tractions",
            "Attrape la barre, bras tendus, pieds décollés du sol.", "Épaules engagées (éloigne-les des oreilles), corps gainé.", "Tiens la position sans te balancer jusqu'à la fin du minuteur.", "C'est l'exercice de base pour la poigne et la traction.",
            aDuree = true),
        ex("rowing-barre", "Rowing barre penché", Groupe.DOS, Besoin.SALLE, true, AnimationPattern.PULL_HORIZONTAL, "rowing-halteres",
            "Buste penché à 45°, dos plat, genoux fléchis.", "Tire la barre vers le bas du ventre.", "Serre les omoplates en haut.", "Descends en contrôlant."),
        ex("rowing-halteres", "Rowing unilatéral aux haltères", Groupe.DOS, Besoin.HALTERES, true, AnimationPattern.PULL_HORIZONTAL, "superman",
            "Un genou et une main sur le banc, dos plat.", "Tire l'haltère vers la hanche, coude près du corps.", "Serre l'omoplate en haut.", "Descends lentement, puis change de côté."),
        ex("tirage-vertical", "Tirage vertical à la poulie", Groupe.DOS, Besoin.SALLE, true, AnimationPattern.PULL_VERTICAL, "tractions",
            "Assis, cuisses bloquées, prise large.", "Tire la barre vers le haut de la poitrine.", "Poitrine sortie, ne te penche pas trop en arrière.", "Remonte en contrôlant jusqu'à l'étirement."),
        ex("souleve-terre-halteres", "Soulevé de terre roumain aux haltères", Groupe.DOS, Besoin.HALTERES, true, AnimationPattern.HINGE, "superman",
            "Haltères devant les cuisses, genoux légèrement fléchis.", "Pousse les hanches vers l'arrière, dos plat.", "Descends le long des cuisses jusqu'à l'étirement des ischios.", "Remonte en poussant les hanches vers l'avant."),
        ex("superman", "Superman au sol", Groupe.DOS, Besoin.CORPS, false, AnimationPattern.SUPERMAN, "rowing-halteres",
            "Allongé sur le ventre, bras tendus devant.", "Décolle bras, poitrine et cuisses du sol.", "Tiens 1 à 2 secondes en haut.", "Redescends lentement."),
        // ---- Jambes ----
        ex("squat-barre", "Squat à la barre", Groupe.JAMBES, Besoin.SALLE, true, AnimationPattern.SQUAT, "goblet-squat",
            "Barre sur le haut du dos, pieds largeur d'épaules.", "Descends en poussant les hanches en arrière, genoux vers l'extérieur.", "Cuisses au moins parallèles au sol.", "Pousse dans tout le pied pour remonter."),
        ex("goblet-squat", "Goblet squat aux haltères", Groupe.JAMBES, Besoin.HALTERES, true, AnimationPattern.SQUAT, "squat-poids-corps",
            "Tiens un haltère contre la poitrine.", "Descends entre les talons, buste droit.", "Genoux dans l'axe des pieds.", "Remonte en poussant le sol."),
        ex("squat-poids-corps", "Squat au poids du corps", Groupe.JAMBES, Besoin.CORPS, true, AnimationPattern.SQUAT, "goblet-squat",
            "Pieds largeur d'épaules, bras devant toi.", "Descends les hanches en arrière et en bas.", "Talons toujours au sol.", "Remonte en contractant les fessiers."),
        ex("presse-jambes", "Presse à jambes", Groupe.JAMBES, Besoin.SALLE, true, AnimationPattern.SQUAT, "squat-barre",
            "Pieds au centre du plateau, largeur d'épaules.", "Descends jusqu'à 90° aux genoux.", "Ne verrouille pas les genoux en haut.", "Pousse avec tout le pied."),
        ex("fentes-halteres", "Fentes marchées aux haltères", Groupe.JAMBES, Besoin.HALTERES, true, AnimationPattern.LUNGE, "fentes-place",
            "Un haltère dans chaque main, fais un grand pas en avant.", "Descends le genou arrière vers le sol, buste droit.", "Pousse dans le talon avant pour avancer.", "Alterne les jambes."),
        ex("fentes-place", "Fentes sur place", Groupe.JAMBES, Besoin.CORPS, true, AnimationPattern.LUNGE, "fentes-halteres",
            "Fais un pas en avant, pieds écartés avant/arrière.", "Descends verticalement, genou avant aligné avec le pied.", "Remonte en poussant dans le talon avant.", "Fais toutes les reps, puis change de côté."),
        ex("pont-fessier", "Pont fessier au sol", Groupe.JAMBES, Besoin.CORPS, false, AnimationPattern.HINGE, "squat-poids-corps",
            "Allongé sur le dos, genoux fléchis, pieds au sol.", "Pousse les hanches vers le plafond.", "Contracte fort les fessiers 1 seconde en haut.", "Redescends sans poser complètement."),
        ex("mollets-debout", "Mollets debout", Groupe.JAMBES, Besoin.CORPS, false, AnimationPattern.MOLLETS, "mollets-halteres",
            "Debout, avant-pieds sur une marche si possible.", "Monte sur la pointe des pieds le plus haut possible.", "Pause 1 seconde en haut.", "Descends lentement sous le niveau de la marche."),
        ex("mollets-halteres", "Mollets aux haltères", Groupe.JAMBES, Besoin.HALTERES, false, AnimationPattern.MOLLETS, "mollets-debout",
            "Un haltère dans une main, appuie-toi de l'autre.", "Monte sur la pointe du pied.", "Pause en haut, descends lentement.", "Fais les deux côtés."),
        // ---- Épaules ----
        ex("dev-militaire-barre", "Développé militaire à la barre", Groupe.EPAULES, Besoin.SALLE, true, AnimationPattern.PUSH_VERTICAL, "dev-epaules-halteres",
            "Barre au niveau des clavicules, gainage fort.", "Pousse la barre au-dessus de la tête en rentrant légèrement la tête.", "Verrouille bras tendus, épaules hautes.", "Redescends aux clavicules en contrôlant."),
        ex("dev-epaules-halteres", "Développé épaules aux haltères", Groupe.EPAULES, Besoin.HALTERES, true, AnimationPattern.PUSH_VERTICAL, "pike-pompes",
            "Assis ou debout, haltères à hauteur d'épaules.", "Pousse au-dessus de la tête sans cambrer.", "Haltères presque joints en haut.", "Descends lentement aux oreilles."),
        ex("pike-pompes", "Pompes pike", Groupe.EPAULES, Besoin.CORPS, true, AnimationPattern.PUSH_VERTICAL, "dev-epaules-halteres",
            "Position de pompe, hanches hautes en V inversé.", "Descends la tête vers le sol entre les mains.", "Pousse pour remonter.", "Garde les jambes presque tendues."),
        ex("elevations-laterales", "Élévations latérales aux haltères", Groupe.EPAULES, Besoin.HALTERES, false, AnimationPattern.ELEVATION_LATERALE, "dev-epaules-halteres",
            "Haltères le long du corps, coudes légèrement fléchis.", "Lève les bras sur les côtés jusqu'à hauteur d'épaules.", "Ne dépasse pas la ligne des épaules.", "Descends lentement, sans élan."),
        ex("oiseau-halteres", "Oiseau penché aux haltères", Groupe.EPAULES, Besoin.HALTERES, false, AnimationPattern.ELEVATION_LATERALE, "superman",
            "Buste penché, dos plat, haltères sous la poitrine.", "Ouvre les bras sur les côtés en serrant les omoplates.", "Coudes légèrement fléchis.", "Descends en contrôlant."),
        // ---- Bras ----
        ex("curl-barre", "Curl à la barre", Groupe.BRAS, Besoin.SALLE, false, AnimationPattern.CURL, "curl-halteres",
            "Barre en prise supination, coudes collés au corps.", "Monte la barre en contractant les biceps.", "Ne balance pas le buste.", "Descends lentement jusqu'à tendre presque les bras."),
        ex("curl-halteres", "Curl aux haltères", Groupe.BRAS, Besoin.HALTERES, false, AnimationPattern.CURL, "curl-marteau",
            "Un haltère dans chaque main, paumes vers les cuisses.", "Monte en tournant la paume vers le haut.", "Coudes fixes, près du corps.", "Descends en contrôlant, alterne si tu veux."),
        ex("curl-marteau", "Curl marteau", Groupe.BRAS, Besoin.HALTERES, false, AnimationPattern.CURL, "curl-halteres",
            "Haltères en prise neutre (paumes face à face).", "Monte sans bouger les coudes.", "Contracte en haut.", "Descends lentement."),
        ex("barre-front", "Barre au front", Groupe.BRAS, Besoin.SALLE, false, AnimationPattern.EXTENSION_TRICEPS, "extension-halteres",
            "Allongé, barre bras tendus au-dessus de la poitrine.", "Fléchis les coudes pour descendre la barre vers le front.", "Coudes fixes, pointés vers le plafond.", "Tends les bras en contractant les triceps."),
        ex("extension-halteres", "Extension triceps aux haltères", Groupe.BRAS, Besoin.HALTERES, false, AnimationPattern.EXTENSION_TRICEPS, "dips",
            "Un haltère tenu à deux mains derrière la tête.", "Descends l'haltère en fléchissant les coudes.", "Coudes près de la tête, pointés vers l'avant.", "Tends les bras en haut."),
        ex("kickback", "Kickback triceps", Groupe.BRAS, Besoin.HALTERES, false, AnimationPattern.EXTENSION_TRICEPS, "extension-halteres",
            "Penché, un genou sur le banc, bras plié à 90°.", "Tends l'avant-bras vers l'arrière.", "Le haut du bras reste fixe et horizontal.", "Reviens lentement à 90°."),
        // ---- Abdos ----
        ex("crunch", "Crunch au sol", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.CRUNCH, "releve-jambes",
            "Allongé, genoux fléchis, mains derrière la tête sans tirer.", "Enroule le buste en expirant.", "Décolle les omoplates du sol.", "Redescends lentement."),
        ex("planche", "Planche", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.PLANCHE, "crunch",
            "Sur les avant-bras et les orteils, corps en ligne droite.", "Contracte abdos et fessiers.", "Ne laisse pas les hanches tomber.", "Respire régulièrement et tiens la position jusqu'à la fin du minuteur.",
            aDuree = true),
        ex("releve-jambes", "Relevé de jambes au sol", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.LEG_RAISE, "crunch",
            "Allongé, mains sous les fesses.", "Lève les jambes tendues jusqu'à la verticale.", "Descends lentement sans poser les talons.", "Le bas du dos reste plaqué au sol."),
        ex("russian-twist", "Russian twist", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.TWIST, "planche",
            "Assis, genoux fléchis, buste légèrement penché en arrière.", "Tourne le buste à gauche puis à droite.", "Suis les mains du regard.", "Garde le mouvement contrôlé."),
        ex("releve-jambes-suspendu", "Relevé de jambes suspendu", Groupe.ABDOS, Besoin.BARRE_FIXE, true, AnimationPattern.LEG_RAISE, "releve-jambes",
            "Suspendu à la barre fixe, bras tendus, corps gainé et immobile.", "Lève les jambes (tendues ou genoux fléchis si c'est trop dur) jusqu'à l'horizontale.", "Ne te balance pas : pars d'un arrêt complet.", "Redescends lentement sans élan."),
        // ---- Cardio (v3.1) ----
        ex("velo-endurance", "Vélo stationnaire — endurance", Groupe.CARDIO, Besoin.VELO_STATIONNAIRE, false, AnimationPattern.VELO, "velo-intervalles",
            "Règle la selle : jambe presque tendue quand la pédale est en bas.", "Pédale à rythme régulier, tu dois pouvoir parler par petites phrases.", "Résistance moyenne, cadence stable pendant tout le bloc.", "Respire profondément, épaules relâchées.",
            aDuree = true),
        ex("velo-intervalles", "Vélo stationnaire — intervalles", Groupe.CARDIO, Besoin.VELO_STATIONNAIRE, false, AnimationPattern.VELO, "velo-endurance",
            "Le minuteur guide les phases : 30 secondes VITE, puis 60 secondes LENT, en boucle.", "Phase vite : résistance plus forte, pédale le plus vite possible en restant assis.", "Phase lente : résistance légère, récupère en pédalant doucement.", "Tiens jusqu'à la fin du bloc : chaque cycle terminé est une victoire !",
            aDuree = true, intervalles = true),
        // ============ v4.0 — exercices ajoutés alors SANS GIF ; v4.2.2 : 23 ont reçu leur GIF réel, 9 restent en schéma ============
        // ---- Dos / charnière de hanche ----
        ex("souleve-roumain-barre", "Soulevé de terre roumain à la barre", Groupe.DOS, Besoin.SALLE, true, AnimationPattern.HINGE, "souleve-terre-halteres",
            "Barre devant les cuisses, genoux légèrement fléchis.", "Pousse les hanches vers l'arrière, dos plat.", "Descends jusqu'à l'étirement des ischios.", "Remonte en poussant les hanches vers l'avant."),
        ex("hip-thrust", "Hip thrust (poussée de hanches)", Groupe.JAMBES, Besoin.SALLE, true, AnimationPattern.HINGE, "pont-fessier",
            "Haut du dos appuyé sur un banc, barre ou haltère sur les hanches.", "Pousse les hanches jusqu'à aligner cuisses et buste.", "Contracte les fessiers 1 seconde en haut.", "Redescends en contrôlant."),
        ex("good-morning", "Good morning léger", Groupe.DOS, Besoin.SALLE, true, AnimationPattern.HINGE, "souleve-roumain-barre",
            "Barre légère sur le haut du dos, genoux souples.", "Incline le buste en poussant les hanches en arrière, dos plat.", "Descends jusqu'à sentir les ischios, sans arrondir le dos.", "Remonte lentement. Charge légère obligatoire."),
        ex("tirage-elastique", "Tirage horizontal à l'élastique", Groupe.DOS, Besoin.CORPS, false, AnimationPattern.PULL_HORIZONTAL, "rowing-halteres",
            "Élastique fixé devant toi à hauteur de poitrine.", "Tire les coudes vers l'arrière en serrant les omoplates.", "Marque une pause en arrière.", "Reviens lentement sans relâcher l'élastique d'un coup."),
        ex("face-pull", "Face pull à la poulie", Groupe.EPAULES, Besoin.SALLE, false, AnimationPattern.PULL_HORIZONTAL, "oiseau-halteres",
            "Corde à la poulie haute, prise à deux mains.", "Tire vers le visage, coudes hauts et écartés.", "Serre l'arrière des épaules.", "Reviens en contrôlant."),
        ex("tirage-vertical-serre", "Tirage vertical prise serrée", Groupe.DOS, Besoin.SALLE, true, AnimationPattern.PULL_VERTICAL, "tirage-vertical",
            "Prise serrée (triangle) à la poulie haute.", "Tire vers le haut de la poitrine, buste droit.", "Serre les dorsaux en bas.", "Remonte jusqu'à l'étirement complet."),
        // ---- Jambes ----
        ex("squat-bulgare", "Squat bulgare", Groupe.JAMBES, Besoin.CORPS, true, AnimationPattern.LUNGE, "fentes-place",
            "Pied arrière surélevé sur une chaise ou un banc.", "Descends verticalement, buste droit.", "Genou avant dans l'axe du pied.", "Pousse dans le talon avant pour remonter. Fais les deux côtés."),
        ex("fentes-marchees", "Fentes marchées au poids du corps", Groupe.JAMBES, Besoin.CORPS, true, AnimationPattern.LUNGE, "fentes-halteres",
            "Fais un grand pas en avant.", "Descends le genou arrière vers le sol.", "Enchaîne directement avec l'autre jambe en avançant.", "Buste droit, pas réguliers."),
        ex("fentes-laterales", "Fentes latérales", Groupe.JAMBES, Besoin.CORPS, false, AnimationPattern.LUNGE, "fentes-place",
            "Fais un grand pas de côté.", "Fléchis la jambe du côté du pas, l'autre reste tendue.", "Pousse dans le talon pour revenir au centre.", "Alterne les côtés."),
        ex("squat-sumo", "Squat sumo", Groupe.JAMBES, Besoin.CORPS, true, AnimationPattern.SQUAT, "squat-poids-corps",
            "Pieds très écartés, pointes vers l'extérieur.", "Descends les hanches entre les talons, buste droit.", "Genoux vers l'extérieur.", "Remonte en contractant les fessiers."),
        ex("pont-une-jambe", "Pont fessier une jambe", Groupe.JAMBES, Besoin.CORPS, false, AnimationPattern.HINGE, "pont-fessier",
            "Allongé, une jambe tendue vers le plafond, l'autre pied au sol.", "Pousse les hanches vers le haut sur une jambe.", "Hanches droites, sans basculer.", "Redescends lentement. Fais les deux côtés."),
        ex("step-up", "Step-up (montée de marche)", Groupe.JAMBES, Besoin.CORPS, true, AnimationPattern.LUNGE, "fentes-place",
            "Un pied entièrement sur une marche stable.", "Monte en poussant dans ce pied, sans élan de l'autre jambe.", "Contrôle la descente.", "Fais toutes les reps d'un côté, puis l'autre."),
        ex("mollets-assis", "Mollets assis", Groupe.JAMBES, Besoin.HALTERES, false, AnimationPattern.MOLLETS, "mollets-halteres",
            "Assis, avant-pieds sur une marche, charge sur les genoux si tu en as une.", "Monte sur la pointe des pieds.", "Pause en haut.", "Descends lentement sous le niveau de la marche."),
        // ---- Pectoraux / épaules / bras ----
        ex("pompes-declinees", "Pompes déclinées", Groupe.PECTORAUX, Besoin.CORPS, true, AnimationPattern.PUSH_HORIZONTAL, "pompes",
            "Pieds surélevés sur une chaise, mains au sol sous les épaules.", "Corps gainé en ligne droite.", "Descends la poitrine vers le sol.", "Pousse fort pour remonter."),
        ex("pompes-diamant", "Pompes diamant", Groupe.PECTORAUX, Besoin.CORPS, false, AnimationPattern.PUSH_HORIZONTAL, "pompes",
            "Mains rapprochées sous la poitrine, pouces et index qui se touchent.", "Descends en gardant les coudes près du corps.", "Poitrine vers les mains.", "Pousse en contractant les triceps."),
        ex("dips-barre-fixe", "Dips à la barre fixe (barres parallèles)", Groupe.PECTORAUX, Besoin.BARRE_FIXE, true, AnimationPattern.DIP, "dips",
            "Aux barres parallèles, bras tendus, corps gainé.", "Descends en fléchissant les coudes, buste légèrement penché.", "Descends jusqu'à 90° aux coudes maximum.", "Pousse jusqu'à tendre les bras, sans élan."),
        ex("elevation-frontale", "Élévation frontale aux haltères", Groupe.EPAULES, Besoin.HALTERES, false, AnimationPattern.ELEVATION_LATERALE, "elevations-laterales",
            "Haltères devant les cuisses, paumes vers toi.", "Lève un bras (ou les deux) devant toi jusqu'à hauteur d'épaules.", "Ne balance pas le buste.", "Descends lentement."),
        ex("curl-incline", "Curl incliné aux haltères", Groupe.BRAS, Besoin.HALTERES, false, AnimationPattern.CURL, "curl-halteres",
            "Assis sur banc incliné, bras qui pendent vers le sol.", "Monte les haltères sans avancer les coudes.", "Contracte fort en haut.", "Descends jusqu'à l'étirement complet."),
        ex("curl-concentration", "Curl concentration", Groupe.BRAS, Besoin.HALTERES, false, AnimationPattern.CURL, "curl-halteres",
            "Assis, coude calé contre l'intérieur de la cuisse.", "Monte l'haltère vers l'épaule.", "Le haut du bras ne bouge pas.", "Descends lentement."),
        // ---- Abdos / gainage ----
        ex("gainage-lateral", "Gainage latéral", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.PLANCHE, "planche",
            "Sur un avant-bras, corps en ligne droite, pieds l'un sur l'autre.", "Hanches hautes, ne laisse rien tomber.", "Respire régulièrement et tiens jusqu'à la fin du minuteur.", "Fais les deux côtés.", aDuree = true),
        ex("dead-bug", "Dead bug", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.CRUNCH, "crunch",
            "Allongé, bras vers le plafond, hanches et genoux à 90°.", "Descends lentement un bras et la jambe opposée en expirant.", "Le bas du dos reste plaqué au sol.", "Reviens et alterne."),
        exs("bird-dog", "Bird-dog", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.BIRD_DOG, "superman",
            "À quatre pattes, dos plat.", "Tends un bras devant et la jambe opposée derrière, en ligne.", "Tiens 2 secondes sans basculer les hanches.", "Reviens et alterne."),
        ex("crunch-inverse", "Crunch inversé", Groupe.ABDOS, Besoin.CORPS, false, AnimationPattern.LEG_RAISE, "releve-jambes",
            "Allongé, genoux fléchis à 90°, mains au sol.", "Enroule le bassin vers la poitrine en expirant.", "Décolle légèrement les hanches du sol.", "Redescends lentement, sans élan."),
        // ---- Cardio poids du corps ----
        ex("burpees", "Burpees", Groupe.CARDIO, Besoin.CORPS, true, AnimationPattern.SQUAT, "squat-poids-corps",
            "Pars debout, descends en squat et pose les mains au sol.", "Lance les pieds en arrière en position de planche.", "Reviens en squat et saute en l'air.", "Enchaîne à ton rythme, technique propre avant la vitesse."),
        ex("mountain-climbers", "Mountain climbers", Groupe.CARDIO, Besoin.CORPS, false, AnimationPattern.PLANCHE, "planche",
            "En position de planche, mains sous les épaules.", "Ramène un genou vers la poitrine, puis l'autre, en alternant vite.", "Hanches basses et stables.", "Respire régulièrement."),
        exs("jumping-jacks", "Jumping jacks", Groupe.CARDIO, Besoin.CORPS, false, AnimationPattern.JUMPING_JACK, "mollets-debout",
            "Pars debout, pieds joints, bras le long du corps.", "Saute en écartant les pieds et en levant les bras au-dessus de la tête.", "Reviens en un saut.", "Reste léger sur les pieds, rythme régulier."),
        // ---- Mobilité / étirements (groupe MOBILITE) ----
        exs("mobilite-hanches", "Mobilité des hanches (90/90)", Groupe.MOBILITE, Besoin.CORPS, false, AnimationPattern.ETIREMENT, "squat-poids-corps",
            "Assis, genoux fléchis à 90° devant toi.", "Bascule les deux genoux d'un côté puis de l'autre, lentement.", "Buste droit, sans forcer.", "Respire et gagne un peu d'amplitude à chaque passage."),
        ex("mobilite-epaules", "Mobilité des épaules (bâton)", Groupe.MOBILITE, Besoin.CORPS, false, AnimationPattern.ETIREMENT, "dev-epaules-halteres",
            "Tiens un manche léger à deux mains, prise large.", "Passe-le lentement au-dessus de la tête puis derrière, bras tendus.", "Ne force jamais sur une douleur.", "Reviens lentement. Amplitude confortable uniquement."),
        ex("chat-vache", "Chat-vache", Groupe.MOBILITE, Besoin.CORPS, false, AnimationPattern.ETIREMENT, "superman",
            "À quatre pattes, mains sous les épaules.", "En inspirant, creuse doucement le dos et lève la tête.", "En expirant, arrondis le dos comme un chat fâché.", "Alterne lentement, sans forcer."),
        ex("etirement-ischios", "Étirement ischios", Groupe.MOBILITE, Besoin.CORPS, false, AnimationPattern.ETIREMENT, "souleve-terre-halteres",
            "Une jambe tendue devant, talon au sol, pointe vers le haut.", "Incline le buste vers l'avant, dos plat, jusqu'à l'étirement derrière la cuisse.", "Tiens la position en respirant, sans rebondir.", "Fais les deux côtés.", aDuree = true),
        exs("etirement-quadriceps", "Étirement quadriceps debout", Groupe.MOBILITE, Besoin.CORPS, false, AnimationPattern.ETIREMENT, "fentes-place",
            "Debout, appuie-toi d'une main si besoin.", "Attrape ta cheville et ramène le talon vers la fesse.", "Genoux côte à côte, buste droit.", "Tiens en respirant. Fais les deux côtés.", aDuree = true),
        exs("etirement-pectoraux", "Étirement pectoraux à la porte", Groupe.MOBILITE, Besoin.CORPS, false, AnimationPattern.ETIREMENT, "ecarte-halteres",
            "Avant-bras contre un cadre de porte, coude à hauteur d'épaule.", "Avance doucement jusqu'à sentir l'étirement devant l'épaule et la poitrine.", "Tiens en respirant, sans forcer.", "Fais les deux côtés.", aDuree = true)
    )

    /**
     * Correspondance exercice -> nom (anglais) de l'exercice source, dont
     * l'animation « exercices/<id>.gif » est issue. Deux sources :
     * - hasaneyldrm/exercises-dataset : GIF animés (© Gym visual) ;
     * - yuhonas/free-exercise-db : ANIMATIONS PHOTO 2 POSITIONS (voir
     *   [animationsPhotoFreedb]) — un GIF construit en alternant les deux
     *   photos réelles début/fin du mouvement (fondu léger), faute de GIF
     *   animé du mouvement dans le dataset principal.
     * Ajoutée en v2.0.1 pour figer la correspondance sémantique : un test unitaire
     * vérifie que les exercices sensibles (squat, goblet, développé couché, pompes,
     * développé épaules…) pointent bien vers un nom de dataset contenant le mot-clé
     * du mouvement attendu — et non vers celui d'un autre exercice.
     */
    /** v4.2.3 — exercices dont l'animation est une PHOTO 2 POSITIONS free-exercise-db (pas un GIF © Gym visual). */
    val animationsPhotoFreedb: Set<String> = setOf("hip-thrust", "face-pull", "chat-vache")
    val nomsDatasetGif: Map<String, String> = mapOf(
        "dev-couche-barre" to "barbell bench press",
        "dev-couche-halteres" to "dumbbell bench press",
        "dev-incline-halteres" to "dumbbell incline bench press",
        "pompes" to "push-up",
        "pompes-genoux" to "close-grip push-up (on knees)",
        "pompes-mur" to "push-up (wall)",
        "ecarte-halteres" to "dumbbell fly",
        "dips" to "bench dip",
        "tractions" to "pull-up",
        "rowing-barre" to "barbell bent over row",
        "rowing-halteres" to "dumbbell one arm bent-over row",
        // v4.2.3 (tour complet) : l'ancien GIF était en réalité le « cable
        // cross-over lateral pulldown » (DEBOUT entre deux poulies) — pas le
        // tirage vertical assis des consignes. Remplacé par le vrai
        // « cable pulldown (pro lat bar) » : assis, prise large, barre à la poitrine.
        "tirage-vertical" to "cable pulldown (pro lat bar)",
        "souleve-terre-halteres" to "dumbbell romanian deadlift",
        "superman" to "back extension on exercise ball",
        "squat-barre" to "barbell full squat",
        "goblet-squat" to "dumbbell goblet squat",
        "squat-poids-corps" to "potty squat",
        "presse-jambes" to "sled 45° leg press",
        "fentes-halteres" to "dumbbell lunge",
        "fentes-place" to "forward lunge",
        "pont-fessier" to "low glute bridge on floor",
        "mollets-debout" to "bodyweight standing calf raise",
        "mollets-halteres" to "dumbbell standing calf raise",
        "dev-militaire-barre" to "barbell standing wide military press",
        "dev-epaules-halteres" to "dumbbell seated shoulder press",
        "pike-pompes" to "pike-to-cobra push-up",
        "elevations-laterales" to "dumbbell lateral raise",
        "oiseau-halteres" to "dumbbell rear lateral raise",
        "curl-barre" to "barbell curl",
        "curl-halteres" to "dumbbell biceps curl",
        "curl-marteau" to "dumbbell hammer curl",
        "barre-front" to "barbell lying triceps extension skull crusher",
        "extension-halteres" to "dumbbell seated triceps extension",
        "kickback" to "dumbbell kickback",
        "crunch" to "crunch floor",
        "planche" to "weighted front plank",
        "releve-jambes" to "lying leg raise flat bench",
        "russian-twist" to "russian twist",
        // v3.1 — nouveaux exercices (même dataset, médias © Gym visual)
        "chin-up" to "chin-up",
        "traction-negative" to "assisted pull-up", // pas de « negative pull-up » dans le dataset : variante progression assistée
        "suspension-barre" to "pull-up", // la suspension est la position de départ de la traction
        "releve-jambes-suspendu" to "hanging leg raise",
        "velo-endurance" to "stationary bike walk",
        "velo-intervalles" to "stationary bike run v. 3",
        // v4.2.2 — GIFs téléchargés pour 23 des 32 exercices « schéma » de la
        // v4.0 (le téléchargement du dataset, bloqué en v4.0, passe par curl).
        // Correspondances EXACTES (nom dataset = mouvement de l'exercice) :
        "souleve-roumain-barre" to "barbell romanian deadlift",
        "good-morning" to "barbell good morning",
        "tirage-vertical-serre" to "cable lateral pulldown with v-bar",
        "fentes-marchees" to "walking lunge",
        "pont-une-jambe" to "single leg bridge with outstretched leg",
        "mollets-assis" to "dumbbell seated calf raise",
        "pompes-declinees" to "decline push-up",
        "pompes-diamant" to "diamond push-up",
        "dips-barre-fixe" to "chest dip",
        "elevation-frontale" to "dumbbell front raise",
        "curl-incline" to "dumbbell incline curl",
        "curl-concentration" to "dumbbell concentration curl",
        "dead-bug" to "dead bug",
        "crunch-inverse" to "reverse crunch",
        "burpees" to "burpee",
        "mountain-climbers" to "mountain climber",
        // VARIANTES ASSUMÉES v4.2.2 (mouvement vérifié identique sur les
        // images du GIF, exécution/charge différente — jamais un autre
        // mouvement) :
        "squat-bulgare" to "dumbbell single leg split squat", // bulgare exact (pied arrière sur banc, vérifié visuellement) mais haltères en main ; le « split squats » poids du corps du dataset garde le pied arrière AU SOL (rejeté), les variantes barre/haltères ont le pied sur banc
        "fentes-laterales" to "barbell lateral lunge", // même fente latérale, barre au lieu du poids du corps (aucune version poids du corps dans le dataset)
        "squat-sumo" to "smith sumo squat", // même squat sumo, machine Smith au lieu du poids du corps (seule version du dataset)
        "step-up" to "dumbbell step-up", // même montée de marche, haltères en main (aucune version poids du corps dans le dataset)
        "tirage-elastique" to "resistance band seated straight back row", // même tirage horizontal à l'élastique, position assise au lieu de debout
        "gainage-lateral" to "side bridge v. 2", // le « side bridge » du dataset EST le gainage latéral sur avant-bras (vérifié visuellement)
        "etirement-ischios" to "standing hamstring and calf stretch with strap", // même étirement ischios debout, avec sangle ; les versions allongées du dataset ont été rejetées (position contraire aux consignes)
        // v4.2.3 — le « chest and front of shoulder stretch » du dataset EST le
        // passage du bâton au-dessus de la tête puis derrière (vérifié sur ses
        // 12 images) : c'est exactement la mobilité d'épaules au bâton. Il avait
        // été rejeté en v4.2.2 POUR etirement-pectoraux (à raison : ce n'est pas
        // un étirement à la porte), mais jamais évalué pour cet exercice-ci.
        "mobilite-epaules" to "chest and front of shoulder stretch",
        // v4.2.3 — ANIMATIONS PHOTO 2 POSITIONS (dépôt yuhonas/free-exercise-db,
        // licence libre) : aucun GIF du mouvement dans hasaneyldrm, mais les
        // deux photos réelles début/fin du BON mouvement existent là-bas.
        // Paires vérifiées visuellement une à une (voir animationsPhotoFreedb).
        "hip-thrust" to "Barbell Hip Thrust (free-exercise-db)", // dos sur banc, barre sur les hanches : le vrai hip thrust (le « barbell glute bridge » de hasaneyldrm est un pont au SOL, rejeté)
        "face-pull" to "Face Pull (free-exercise-db)", // corde à la poulie tirée vers le visage, coudes hauts
        "chat-vache" to "Cat Stretch (free-exercise-db)" // à quatre pattes : dos creux léger -> dos rond franc, les deux extrémités du chat-vache
        // Restent en SCHÉMA (v4.2.3, revérifiés sous tous les noms plausibles
        // dans les DEUX dépôts) :
        // bird-dog (absent des deux dépôts), jumping-jacks (l'entrée
        // free-exercise-db n'a AUCUNE image ; « star jump » et « jack jump »
        // de hasaneyldrm sont d'autres sauts, vérifiés), mobilite-hanches
        // (pas de 90/90 ; la rotation interne assise à l'élastique est un
        // autre exercice, vérifié), etirement-quadriceps (aucune version
        // debout talon-fesse : seulement allongé/côté/à genoux/surélevée,
        // vérifiées), etirement-pectoraux (pas d'étirement à la porte ;
        // « dynamic chest stretch » est un balancement sans appui et
        // « back pec stretch » un appui sur banc, vérifiés et rejetés).
    )

    private val parId = exercices.associateBy { it.id }
    /**
     * Exercice du catalogue. Repli sur le premier exercice si l'id est inconnu :
     * acceptable pour les ids générés par l'app (plans), JAMAIS pour un id relu
     * depuis le stockage (historique, exclusions) — utiliser [parIdOuNull] ou
     * [nomOuInconnu] dans ce cas, pour ne pas attribuer des données à un autre exercice.
     */
    fun parId(id: String): Exercice = parId[id] ?: exercices.first()

    /** Exercice du catalogue, ou null si l'id est inconnu (ex. exercice retiré dans une version ultérieure). */
    fun parIdOuNull(id: String): Exercice? = parId[id]

    /** Nom affichable d'un id relu du stockage : « Exercice retiré » plutôt que le nom d'un autre exercice. */
    fun nomOuInconnu(id: String): String = parId[id]?.nom ?: "Exercice retiré"
    fun compatibles(e: Equipement): List<Exercice> = exercices.filter { it.compatible(e) }
    fun parGroupe(g: Groupe, e: Equipement): List<Exercice> = compatibles(e).filter { it.groupe == g }

    // ---- v3.0 : sécurité junior ----
    /** Un exercice est sûr pour un profil JUNIOR s'il n'est pas dans la liste d'exclusion explicite. */
    fun juniorSafe(e: Exercice): Boolean = !e.juniorInterdit

    /** Exercices d'un groupe utilisables par CE profil (équipement + filtre junior si < 14 ans). */
    fun parGroupePour(g: Groupe, p: Profil): List<Exercice> =
        parGroupe(g, p.equipement).filter { !p.estJunior() || juniorSafe(it) }

    /**
     * v3.1 — exercices réellement DISPONIBLES pour ce profil avec l'équipement de
     * base [base] (celui du mode du jour) : tient compte des équipements « en plus »
     * du profil (vélo / barre fixe à la maison) via Exercice.disponible, + filtre junior.
     */
    fun disponiblesPour(p: Profil, base: Equipement = p.equipement): List<Exercice> =
        exercices.filter { it.disponible(base, p) }
            .filter { !p.estJunior() || juniorSafe(it) }

    /** Même chose, restreinte à un groupe musculaire. */
    fun parGroupeDisponibles(g: Groupe, p: Profil, base: Equipement = p.equipement): List<Exercice> =
        disponiblesPour(p, base).filter { it.groupe == g }

    /** Toute la bibliothèque utilisable par CE profil (équipement + filtre junior si < 14 ans). */
    fun compatiblesPour(p: Profil, e: Equipement = p.equipement): List<Exercice> =
        disponiblesPour(p, e)

    /**
     * v4.0 — une limite/blessure déclarée du profil évince les mouvements qui la
     * heurtent (règle simple, prudente et documentée) :
     * - « dos » : charnière de hanche chargée (patterns HINGE) et rowing barre évités ;
     * - « genoux » : squats et fentes composés évités ;
     * - « epaules » : poussée verticale évitée ;
     * - « poignets » : pompes et planche au sol évitées.
     */
    fun heurteLimite(e: Exercice, limites: Set<String>): Boolean {
        if (limites.isEmpty()) return false
        return limites.any { limite ->
            when (limite) {
                "dos" -> e.id in setOf(
                    "squat-barre", "rowing-barre", "souleve-roumain-barre",
                    "good-morning", "souleve-terre-halteres"
                )
                "genoux" -> e.compose && (e.animationPattern == AnimationPattern.SQUAT || e.animationPattern == AnimationPattern.LUNGE)
                "epaules" -> e.animationPattern == AnimationPattern.PUSH_VERTICAL
                "poignets" -> e.id in setOf(
                    "pompes", "pompes-genoux", "pompes-declinees", "pompes-diamant",
                    "pike-pompes", "burpees", "dips", "dips-barre-fixe", "mountain-climbers"
                )
                else -> false
            }
        }
    }

    /** Exercices de mobilité/étirement (groupe MOBILITE), poids du corps uniquement. */
    fun mobilite(): List<Exercice> = exercices.filter { it.groupe == Groupe.MOBILITE }
}
