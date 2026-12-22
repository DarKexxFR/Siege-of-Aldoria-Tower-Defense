package com.siegeofaldoria.ui;

/** Textes courts de l'interface : chapitres et bestiaire. Le récit est dans {@code story.Story}. */
final class Lore {

    private Lore() {}

    static final String[] NAMES = {
        "Forêt d'Aldoria", "Plaines du Roi", "Désert Brûlant", "Marécages Sombres", "Forteresse", "Mont du Dragon"
    };
    static final String[] DIFFICULTY = { "Facile", "Facile +", "Moyen", "Difficile", "Difficile +", "Expert" };
    static final String[] SUBTITLES = {
        "Les premières ombres", "La marée monte", "Les sables rougis",
        "L'étreinte de l'oubli", "Le dernier rempart", "L'aube ou les cendres"
    };
    static final String[] INTROS = {
        "Les esprits des sources se sont vidés de leur lumière. Les Rangers tiennent la lisière.",
        "Des familles fuient sur la route. Tenez jusqu'à la dernière charrette.",
        "Isaure cherche une stèle sous les ruines. Donnez-lui le temps de la lire.",
        "Le chant de la Pierre s'est tu, et les trolls se réveillent.",
        "Les dragons sont sur Pierre-Grise. Derrière ces murs, il n'y a plus que la capitale.",
        "Un dragon prisonnier de sa parole, et l'homme qui la tient."
    };
    static final String[] VICTORIES = {
        "La lisière est tenue. Dans les sacs des gobelins, pas d'or : des miettes de grain.",
        "Les charrettes sont passées. Un chef orc a posé sa hache, et il a des choses à dire.",
        "La stèle est lue. Le roi voudrait qu'elle ne l'ait jamais été.",
        "Les trolls se rendorment. La voix de Mal'Karath, elle, ne quitte plus personne.",
        "Pierre-Grise tient. Edric a donné sa parole devant un orc, et devant vous.",
        "Le serment est rompu. L'aube se lève sur les deux versants."
    };
    static final String[] DEFEATS = {
        "La lisière est perdue. Maëlle a gardé le chemin en mémoire : on y retourne.",
        "La route est coupée. Il reste des charrettes derrière, on ne peut pas s'arrêter là.",
        "Les ruines sont tombées. Isaure n'a lu que la moitié de la stèle.",
        "La boue a tout avalé. Oswin dit qu'elle rend parfois ce qu'on lui a pris.",
        "La porte a cédé, le donjon tient encore. Berthe recharge.",
        "La Pierre s'éteint. Pas tout à fait. Pas encore."
    };

    /** Fiche d'ennemi : type interne, nom, vies perdues s'il passe, description. */
    record Foe(String type, String name, int lives, String text) {}

    /** Même ordre que Chronicles.FOES : le bestiaire ouvre l'article de même rang. */
    static final Foe[] FOES = {
        new Foe("slim", "Slime", 1, "Fragile, mais il arrive en nombre."),
        new Foe("goblin", "Gobelin", 1, "Très rapide. Il file entre les tours lentes."),
        new Foe("wolf", "Loup affamé", 1, "Le plus rapide. Il saute par-dessus le premier soldat."),
        new Foe("orc", "Orc", 1, "Résistant, avec 10 % d'armure."),
        new Foe("shaman", "Chamane gobelin", 1, "Il soigne ceux qui marchent près de lui. À abattre en premier."),
        new Foe("scorpion", "Scorpion des sables", 1, "Il plonge sous la route : impossible à viser tant qu'il y est."),
        new Foe("troll", "Troll", 2, "20 % d'armure. Il se régénère si on le laisse souffler."),
        new Foe("wisp", "Feu follet", 1, "Ni les soldats, ni les ralentissements ne l'arrêtent."),
        new Foe("skeleton", "Squelette", 1, "Il sort du sol au milieu de la route. Gardez des tours plus loin."),
        new Foe("shield", "Porte-bouclier", 1, "Son bouclier arrête tout, sauf la magie, jusqu'à ce qu'il casse."),
        new Foe("golem", "Golem de lave", 2, "Une fois abattu, il se brise en deux petits golems."),
        new Foe("dragon", "Dragon", 3, "Il vole : les soldats et les lianes ne l'arrêtent pas."),
        new Foe("ignaros", "Ignaros", 10, "Le gardien asservi. Il vole, et ses accès de rage le font accélérer."),
        new Foe("malkarath", "Mal'Karath", 20, "Le sorcier banni. Il invoque des slimes et se protège d'un bouclier."),
    };

    static Foe foe(String type) {
        for (Foe f : FOES) if (f.type.equals(type)) return f;
        return FOES[0];
    }
}
