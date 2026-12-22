package com.siegeofaldoria.ui;

/** Textes affichés par l'interface : chapitres et bestiaire. */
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
        "Les esprits de la forêt se sont corrompus. Les Rangers tiennent la ligne.",
        "Les plaines brûlent. Chaque tour bâtie est une famille sauvée.",
        "Le désert cache des armées entières. La chaleur est votre ennemie.",
        "Les eaux noires dissimulent les trolls. Chaque placement est irréversible.",
        "La Forteresse n'a jamais été assiégée. Ce soir, tout change.",
        "Mal'Karath attend au sommet. C'est ici que tout se termine."
    };
    static final String[] VICTORIES = {
        "La forêt tient. Mais l'armée de Mal'Karath ne fait que commencer.",
        "Les plaines sont sauvées. La horde recule pour mieux se reformer.",
        "Le désert est libre. Les survivants marchent vers la capitale.",
        "Les marécages sont purifiés. Les druides pleurent leurs terres perdues.",
        "La Forteresse tient ! La route vers la capitale est protégée.",
        "Mal'Karath est vaincu. Ignaros s'envole, libéré. Aldoria vit."
    };

    /** Fiche d'ennemi : type interne, nom, vies perdues s'il passe, description. */
    record Foe(String type, String name, int lives, String text) {}

    static final Foe[] FOES = {
        new Foe("slim",      "Slime",      1,  "Fragile, mais il arrive en nombre."),
        new Foe("goblin",    "Gobelin",    1,  "Très rapide. Il file entre les tours lentes."),
        new Foe("orc",       "Orc",        1,  "Résistant, avec 10 % d'armure."),
        new Foe("troll",     "Troll",      2,  "20 % d'armure. Il se régénère si on le laisse souffler."),
        new Foe("dragon",    "Dragon",     3,  "Il vole : les soldats et les lianes ne l'arrêtent pas."),
        new Foe("ignaros",   "Ignaros",    10, "Le dragon asservi. Il vole, et ses accès de rage le font accélérer."),
        new Foe("malkarath", "Mal'Karath", 20, "Le nécromancien. Il invoque des slimes et se protège d'un bouclier."),
    };

    static Foe foe(String type) {
        for (Foe f : FOES) if (f.type.equals(type)) return f;
        return FOES[0];
    }
}
