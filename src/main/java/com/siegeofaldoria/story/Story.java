package com.siegeofaldoria.story;

import java.util.List;
import java.util.Map;

/**
 * Le récit du jeu : personnages, scènes de dialogue et répliques en pleine bataille.
 * Le fil complet de l'histoire est raconté dans LORE.md.
 */
public final class Story {

    private Story() {}

    /** Personnage qui parle ; {@code foe} = du côté de l'Est (cadre rouge, à droite). */
    public enum Speaker {
        NARRATOR ("", "", false),
        EDRIC    ("Edric III", "roi d'Aldoria", false),
        MAELLE   ("Maëlle", "capitaine des Rangers", false),
        OSWIN    ("Oswin", "doyen des druides", false),
        BERTHE   ("Berthe", "ingénieure royale", false),
        ISAURE   ("Isaure", "archiviste de la Tour d'Ivoire", false),
        URZAK    ("Urzak", "chef de clan orc", true),
        MALKARATH("Mal'Karath", "le sorcier banni", true),
        IGNAROS  ("Ignaros", "gardien de la Pierre", true);

        public final String label, role;
        public final boolean foe;

        Speaker(String label, String role, boolean foe) { this.label = label; this.role = role; this.foe = foe; }
    }

    public record Line(Speaker who, String text) {}

    /** Scène de dialogue ; {@code id} sert à retenir qu'elle a déjà été vue. */
    public record Scene(int id, String title, List<Line> lines) {}

    /** Espaces insécables avant la ponctuation double, pour ne jamais la renvoyer seule à la ligne. */
    public static String fr(String s) {
        return s.replaceAll(" ([?!:;»])", "\u00A0$1").replace("« ", "«\u00A0");
    }

    private static Line say(Speaker who, String text) { return new Line(who, fr(text)); }
    private static Line tell(String text)             { return say(Speaker.NARRATOR, text); }

    // ── Scènes ─────────────────────────────────────────────────────────────
    public static final Scene PROLOGUE = new Scene(0, "Prologue", List.of(
        tell("Il y a trois siècles, la terre d'Aldoria se mourait. Un homme gravit le Mont du Dragon et en redescendit roi, avec la lumière de la Pierre de l'Aube."),
        tell("Depuis Aldor le Fondateur, aucune moisson n'a manqué, aucune source ne s'est tarie. Personne, dans le royaume, n'a jamais demandé ce que cette lumière coûtait."),
        tell("Puis, un matin, une source de la forêt est devenue noire."),
        say(Speaker.EDRIC, "Commandant. Les Rangers ne répondent plus depuis la lisière, et mes armées sont à dix jours de marche."),
        say(Speaker.EDRIC, "Votre avant-poste est le seul encore debout sur cette route. Prenez l'or, bâtissez, tenez. Je ne vous demande pas de vaincre. Je vous demande du temps.")
    ));

    private static final Scene[] INTROS = {
        new Scene(1, "Les premières ombres", List.of(
            say(Speaker.MAELLE, "Maëlle, capitaine des Rangers. Vous êtes le renfort ? Tout le renfort ?"),
            say(Speaker.MAELLE, "Bon. Ces choses sortent des sources. Hier encore, on y remplissait nos gourdes."),
            say(Speaker.OSWIN,  "Ce sont les esprits de l'eau, Commandant. Quelqu'un les a vidés de leur lumière. Ne les haïssez pas. Arrêtez-les."),
            say(Speaker.MAELLE, "Placez mes archers dans un virage : ils garderont l'ennemi en vue plus longtemps. Le reste, on l'improvisera."))),
        new Scene(2, "La marée monte", List.of(
            say(Speaker.EDRIC,  "Ces plaines nourrissent tout le royaume. Si elles brûlent, l'hiver nous tuera aussi sûrement que les orcs."),
            say(Speaker.BERTHE, "Berthe, ingénieure royale. J'apporte la poudre. Attendez qu'ils soient bien serrés, et laissez-moi faire."),
            say(Speaker.MAELLE, "Il y a des familles sur la route, derrière nous. Elles marchent lentement."),
            say(Speaker.EDRIC,  "Alors la Garde tiendra jusqu'à la dernière charrette."))),
        new Scene(3, "Les sables rougis", List.of(
            say(Speaker.ISAURE, "Isaure, archiviste de la Tour d'Ivoire. Les cartes du temps d'Aldor dessinent des vergers, ici. Pas du sable."),
            say(Speaker.URZAK,  "Chez nous aussi, il y avait des arbres."),
            say(Speaker.ISAURE, "La lumière de la Pierre recule. Le désert a été touché en premier. Il y a une stèle sous ces ruines, je veux la lire avant qu'ils la brisent."),
            say(Speaker.ISAURE, "Mes mages percent les armures. Gardez-les pour les orcs et les trolls."),
            say(Speaker.URZAK,  "Je suis juste là, tu sais."))),
        new Scene(4, "L'étreinte de l'oubli", List.of(
            say(Speaker.OSWIN,  "Nos morts reposent sous cette boue. La Pierre y chantait, et son chant gardait les trolls endormis. Elle ne chante plus."),
            say(Speaker.MAELLE, "Et le roi se tait. Isaure aussi. Qu'est-ce qu'on nous cache, Commandant ?"),
            say(Speaker.ISAURE, "Un nom rayé des registres : Mal'Karath. On vous a appris qu'il avait voulu voler la Pierre."),
            say(Speaker.ISAURE, "C'est faux. Il était archiviste, comme moi. Et il a lu la même stèle que moi."))),
        new Scene(5, "Le dernier rempart", List.of(
            say(Speaker.EDRIC,  "J'ai fait lire la stèle à voix haute, dans la cour. Tout le monde sait, maintenant."),
            say(Speaker.MAELLE, "Mes Rangers sont restés. Pour les gens derrière ces murs. Pas pour votre sceau."),
            say(Speaker.EDRIC,  "Cela me suffit."),
            say(Speaker.OSWIN,  "Les dragons arrivent. Ce sont les petits d'Ignaros : ils suivent leur père. Mes lianes ne les atteindront pas."),
            say(Speaker.BERTHE, "Alors on lève le nez et on recharge vite. Pierre-Grise n'est jamais tombée. Elle ne va pas commencer avec moi dedans."))),
        new Scene(6, "L'aube ou les cendres", List.of(
            say(Speaker.ISAURE, "Ignaros a juré d'obéir à celui qui tient la Pierre. Aujourd'hui, c'est Mal'Karath. Le dragon n'a pas trahi : il est prisonnier de sa parole."),
            say(Speaker.OSWIN,  "Faites-le tomber. Le Cristal Noir lâchera prise avant lui."),
            say(Speaker.MALKARATH, "Vous montez jusqu'ici pour défendre un vol. Moi, je viens rendre la nuit à ceux qui l'ont faite."),
            say(Speaker.EDRIC,  "Le dragon d'abord, son maître ensuite. Et après, Commandant, il me restera une dette à payer."))),
    };

    private static final Scene[] OUTROS = {
        new Scene(7, "Des sacs vides", List.of(
            say(Speaker.MAELLE, "La lisière est à nous. Mais regardez leurs sacs : ce ne sont pas des sacs de pillards. Ce sont des sacs à grain."),
            say(Speaker.OSWIN,  "Les gobelins des Collines Grises ont toujours volé. Jamais du grain."),
            tell("Au bord de la source noire, l'eau se met à parler."),
            say(Speaker.MALKARATH, "Trois siècles de belles moissons, Aldoria. Profite bien de la dernière."))),
        new Scene(8, "Le prisonnier", List.of(
            say(Speaker.BERTHE, "On a un prisonnier. Un chef, vu l'armure. Il a posé sa hache tout seul."),
            say(Speaker.URZAK,  "Urzak, des Montagnes Noires. Je ne me rends pas. J'en ai assez d'enterrer des jeunes, c'est tout."),
            say(Speaker.EDRIC,  "Pourquoi attaquer un royaume qui ne vous a rien fait ?"),
            say(Speaker.URZAK,  "Rien fait ? Demande à ta Pierre où elle prend sa lumière, petit roi."))),
        new Scene(9, "La stèle", List.of(
            say(Speaker.ISAURE, "« La Pierre éclairera l'Ouest. L'Est paiera. » Et c'est signé Aldor."),
            say(Speaker.EDRIC,  "C'est un faux."),
            say(Speaker.ISAURE, "Sire, c'est votre sceau."),
            tell("Le roi regarde longtemps la pierre gravée."),
            say(Speaker.EDRIC,  "Personne ne doit l'apprendre. Pas avant la fin de la guerre."))),
        new Scene(10, "La voix sous la boue", List.of(
            say(Speaker.MALKARATH, "J'ai demandé au Conseil de partager la lumière. Ils m'ont jeté derrière la montagne, avec tous ceux qui m'avaient cru. Nous étions deux cents."),
            say(Speaker.ISAURE, "Et les autres ?"),
            say(Speaker.MALKARATH, "Ils ont eu froid."),
            say(Speaker.MALKARATH, "Je ne veux plus partager, archiviste. Que l'aube s'éteigne pour tout le monde."),
            say(Speaker.OSWIN,  "La boue se referme. Il a raison sur la faute, Commandant. Pas sur le remède."))),
        new Scene(11, "La parole d'un roi", List.of(
            say(Speaker.URZAK,  "J'ai parlé aux miens, depuis tes remparts. Ceux qui m'entendent encore ont posé les armes. Les autres, le Cristal les tient."),
            say(Speaker.EDRIC,  "Si nous gagnons, je monterai jusqu'à la Pierre et je déferai le serment d'Aldor. Devant vos témoins et les miens."),
            say(Speaker.URZAK,  "Un roi qui rend quelque chose. Ça, je veux le voir."),
            say(Speaker.BERTHE, "Alors en route. J'ai chargé les canons sur les charrettes à blé."))),
        new Scene(12, "Épilogue", List.of(
            say(Speaker.MALKARATH, "Alors elle brillera encore. Pour qui, cette fois ?"),
            say(Speaker.ISAURE, "Pour tout le monde. C'est ce que vous aviez demandé."),
            tell("Le Cristal Noir se fend. Au milieu, il restait un peu de lumière."),
            tell("Edric pose la main sur la Pierre de l'Aube, et reprend la parole qu'Aldor avait donnée."),
            say(Speaker.IGNAROS, "Le serment est rompu. Je suis vieux, roi d'Aldoria. Et je suis libre."),
            tell("Cette année-là, les moissons d'Aldoria furent maigres. Et pour la première fois depuis trois siècles, le blé leva dans les Montagnes Noires."),
            say(Speaker.URZAK,  "Il est mauvais, votre blé."),
            say(Speaker.BERTHE, "Reprends-en, va."),
            tell("Les tours sont restées debout, sur la route entre l'Est et l'Ouest. Plus personne n'y monte la garde. On y allume des feux, pour guider les voyageurs."),
            tell("Aldoria vit."))),
    };

    /** Scène jouée avant le chapitre (1 à 6). */
    public static Scene intro(int level) { return INTROS[level - 1]; }
    /** Scène jouée après la victoire du chapitre (1 à 6). */
    public static Scene outro(int level) { return OUTROS[level - 1]; }

    // ── Répliques en pleine bataille ───────────────────────────────────────
    private static final List<Map<Integer, Line>> BANTER = List.of(
        Map.of(2, say(Speaker.MAELLE, "Des orcs ? Ici ? Les Montagnes Noires sont à trois semaines de marche."),
               4, say(Speaker.OSWIN,  "Un troll de pierre. Mon maître disait qu'ils dormaient pour toujours."),
               5, say(Speaker.MAELLE, "Des loups, avec eux ? Regardez leurs côtes. Ils n'ont pas mangé depuis des semaines."),
               7, say(Speaker.MAELLE, "Quelque chose vole ! Archers, laissez le sol aux autres !"),
              10, say(Speaker.MAELLE, "C'est toute leur avant-garde. Après eux, la forêt respire.")),
        Map.of(3, say(Speaker.BERTHE, "Ils arrivent en tas. J'adore quand ils arrivent en tas."),
               5, say(Speaker.BERTHE, "Celui au bâton recoud les autres en marchant ! Visez-le d'abord."),
               6, say(Speaker.EDRIC,  "La moitié des charrettes est passée. Tenez encore."),
               8, say(Speaker.MAELLE, "Ces orcs ne pillent rien. Ils avancent les yeux vides."),
              10, say(Speaker.EDRIC,  "La dernière charrette est à l'abri. Maintenant, chassez-les.")),
        Map.of(3, say(Speaker.ISAURE, "J'ai dégagé la première ligne. C'est la main d'Aldor, j'en suis sûre."),
               4, say(Speaker.ISAURE, "Le sable bouge... Des scorpions ! Ils plongent sous la route dès qu'on les vise."),
               5, say(Speaker.URZAK,  "Le grand, devant, c'est Gorm. Il m'a appris à marcher. Fais ça vite, Commandant."),
               8, say(Speaker.ISAURE, "Il manque un morceau. Quelqu'un a gratté la pierre exprès."),
              10, say(Speaker.ISAURE, "Je l'ai. Commandant, il faut que le roi voie ça.")),
        Map.of(2, say(Speaker.OSWIN,  "Ne marchez pas sur les pierres rondes. Ce sont des noms."),
               3, say(Speaker.OSWIN,  "Ces lueurs... Je reconnais celle de mon maître. Ni mes racines ni vos soldats ne les retiendront."),
               4, say(Speaker.OSWIN,  "Ils se réveillent tous. Pardon, mes vieux. Rendormez-vous."),
               5, say(Speaker.MAELLE, "La route s'ouvre ! Des squelettes ! Ils sortent du sol, derrière nos premières tours !"),
               7, say(Speaker.BERTHE, "Ma poudre est trempée, mes bottes aussi. Je tire quand même."),
               9, say(Speaker.ISAURE, "Il nous écoute. L'eau noire, partout, c'est lui.")),
        Map.of(3, say(Speaker.URZAK,  "Laissez-moi monter sur le rempart. Ils connaissent ma voix."),
               4, say(Speaker.URZAK,  "La garde des clans. Leurs boucliers arrêtent le fer, pas la magie. J'en ai porté un."),
               5, say(Speaker.EDRIC,  "Mon père disait que ces murs étaient notre honneur. Ce n'étaient que des murs."),
               7, say(Speaker.MAELLE, "Dragons au-dessus de la cour ! Tout le monde aux tours !"),
              10, say(Speaker.BERTHE, "C'est leur dernière charge. Videz les réserves, on ne garde rien.")),
        Map.of(1, say(Speaker.OSWIN,  "Sentez-vous la chaleur ? La Pierre est tout près. Elle appelle."),
               3, say(Speaker.MALKARATH, "Levez-vous, mes deux cents. Nous rentrons chez nous."),
               4, say(Speaker.BERTHE, "C'est la montagne qui marche, maintenant ? Cassez-moi ça ! Ah. Il y en a deux."),
               5, say(Speaker.URZAK,  "Derrière cette crête, c'est chez moi. Regardez comme il y fait noir."),
               8, say(Speaker.ISAURE, "Le ciel s'écarte. Ignaros vient. Gardez de quoi viser haut."),
              10, say(Speaker.EDRIC,  "Voici Mal'Karath. Commandant, terminons ce que mon ancêtre a commencé.")));

    /** Réplique au départ d'une vague, ou null. */
    public static Line banter(int level, int wave) { return BANTER.get(level - 1).get(wave); }

    /** Réplique liée à un boss : moment 0 = arrivée, 1 = mi-vie, 2 = chute. */
    public static Line boss(String name, int moment) {
        return switch (name) {
            case "Ignaros" -> switch (moment) {
                case 0  -> say(Speaker.IGNAROS, "J'ai donné ma parole. Fuyez, petits, avant que je la tienne.");
                case 1  -> say(Speaker.IGNAROS, "Plus fort. Le Cristal se fissure.");
                default -> say(Speaker.IGNAROS, "Enfin... le silence.");
            };
            case "Mal'Karath" -> switch (moment) {
                case 0  -> say(Speaker.MALKARATH, "Deux cents tombes, Commandant. Je connais chaque nom. Combien en connaissez-vous ?");
                case 1  -> say(Speaker.MALKARATH, "Vous vous battez bien, pour des gens qui ont tort.");
                default -> say(Speaker.MALKARATH, "Il fait... clair.");
            };
            default -> null;
        };
    }
}
