package com.siegeofaldoria.story;

import java.util.List;

import com.siegeofaldoria.story.Story.Speaker;

/** Les Chroniques : le savoir du royaume, complété au fil de la campagne. */
public final class Chronicles {

    private Chronicles() {}

    /** Paragraphe lisible une fois le chapitre {@code after} gagné (0 = tout de suite) ; sinon, page arrachée. */
    public record Page(int after, String text) {}

    /** Article ; {@code open} = chapitre à avoir atteint pour le connaître, {@code art} = illustration (voir ChroniclesView). */
    public record Entry(int open, String name, String subtitle, String art, List<Page> pages) {}

    public record Tab(String name, List<Entry> entries) {}

    private static Page p(String text)            { return new Page(0, Story.fr(text)); }
    private static Page p(int after, String text) { return new Page(after, Story.fr(text)); }

    private static Entry who(int open, Speaker s, Page... pages) {
        return new Entry(open, s.label, Character.toUpperCase(s.role.charAt(0)) + s.role.substring(1), "who:" + s.name(), List.of(pages));
    }
    private static Entry foe(String type, String name, String subtitle, Page... pages) {
        return new Entry(1, name, subtitle, "foe:" + type, List.of(pages));
    }
    private static Entry place(int open, String name, String subtitle, String art, Page... pages) {
        return new Entry(open, name, subtitle, "art:" + art, List.of(pages));
    }

    public static final Tab REALM = new Tab("Royaume", List.of(
        place(1, "Aldoria", "Le royaume de l'Ouest", "castle",
            p("Des forêts, des plaines à blé, un désert et des marais, réunis il y a trois siècles sous une seule couronne. On y dit que la terre y est généreuse parce que ses rois sont justes."),
            p("Le royaume s'arrête au Mont du Dragon. Les cartes officielles laissent en blanc ce qu'il y a derrière."),
            p(3, "Les plus vieilles cartes, elles, ne sont pas blanches. Elles montrent des vallées, des rivières et quarante villages à l'est du Mont. Tous barrés à l'encre rouge, de la main d'Aldor.")),
        place(1, "La Pierre de l'Aube", "Source de toute lumière", "portal_volcano",
            p("Un cristal ancien, au sommet du Mont du Dragon. Sa lumière ne se voit pas : elle se mange, elle se boit, elle pousse. Là où elle passe, les sources chantent et les graines lèvent."),
            p("Les druides affirment qu'elle chante aussi pour les pierres, et que ce chant garde endormi ce qui doit dormir."),
            p(3, "La Pierre ne crée rien. Elle déplace. Chaque moisson d'Aldoria a été prise quelque part.")),
        place(1, "Le serment d'Aldor", "An 1 du royaume", "keep",
            p("La légende : Aldor gravit seul le Mont du Dragon, vainquit sa peur, et le gardien de la Pierre lui offrit la lumière pour récompenser son courage."),
            p(3, "La stèle du désert : « La Pierre éclairera l'Ouest. L'Est paiera. » Aldor n'a pas reçu un cadeau. Il a conclu un marché, et il savait qui en réglerait le prix."),
            p(5, "Le serment lie aussi le dragon : Ignaros doit obéir à celui qui tient la Pierre. Aldor pensait que ce serait toujours un roi d'Aldoria.")),
        place(2, "Les Montagnes Noires", "Le pays des orcs", "portal_forest",
            p("Une terre froide et sans soleil, derrière le Mont du Dragon. Les marchands n'y vont pas, il n'y a rien à acheter."),
            p(2, "Urzak raconte que les montagnes n'ont pas toujours été noires. Les plus vieux chants de son clan parlent de cerisiers. Personne, là-bas, ne sait plus à quoi ressemble un cerisier.")),
        place(4, "Le Cristal Noir", "L'ombre de la Pierre", "malkarath",
            p("Là où la lumière a été retirée trop longtemps, il reste un creux. Mal'Karath en a trouvé un éclat dans les mines mortes de l'Est, et l'a monté sur son bâton."),
            p(4, "Le Cristal ne commande pas : il vide. Une source vidée devient un slime. Un guerrier vidé avance tant qu'on ne l'arrête pas. Et celui qui le porte ne vieillit plus, faute d'avoir encore quelque chose à perdre."),
            p(6, "Quand il s'est fendu, il y avait un peu de lumière au milieu. Isaure pense que c'était la sienne.")),
        place(5, "Pierre-Grise", "La forteresse du col", "cannon_tower",
            p("Aldor la fit bâtir face au Mont du Dragon, avec des murs trois fois trop épais pour un royaume sans ennemi."),
            p(5, "On sait maintenant ce qu'il craignait : que quelqu'un vienne réclamer."))));

    public static final Tab PEOPLE = new Tab("Personnages", List.of(
        place(1, "Le Commandant", "Vous", "barracks",
            p("Vous teniez un avant-poste dont personne ne retenait le nom, sur une route où il ne passait rien. C'est la seule raison pour laquelle il était encore debout le matin où la source est devenue noire."),
            p(6, "Le roi a proposé un titre et des terres. Vous avez demandé qu'on laisse les tours où elles sont, et qu'on y mette des lanternes.")),
        who(1, Speaker.EDRIC,
            p("Roi depuis onze ans, dernier descendant d'Aldor. Il connaît le prix du blé dans chaque village et dort mal."),
            p(3, "Quand Isaure lui a lu la stèle, il a d'abord ordonné le silence. Il a tenu neuf jours."),
            p(5, "Il a fait lire la stèle dans la cour de Pierre-Grise, puis il est resté là, à attendre que les soldats partent. Presque aucun n'est parti.")),
        who(1, Speaker.MAELLE,
            p("Capitaine des Rangers de la Forêt, des tireurs formés dès l'enfance à viser entre deux arbres. Elle compte ses flèches et pèse ses mots."),
            p(1, "Elle a gardé un des sacs à grain ramassés à la lisière. Elle ne dit pas pourquoi."),
            p(5, "« Je ne me bats pas pour une couronne. Je me bats pour la charrette qui est derrière moi. »")),
        who(1, Speaker.OSWIN,
            p("Doyen des Tisserands de Nature. Ses druides parlent aux racines, et les racines retiennent ce qui passe. Chaque sort leur coûte un peu de sommeil."),
            p(4, "Il savait que le chant de la Pierre faiblissait. Il l'avait écrit au Conseil, quatre fois. Les lettres sont aux archives, non ouvertes.")),
        who(2, Speaker.BERTHE,
            p("Ingénieure de la Garde Royale. Elle ne croit pas à la magie, elle croit à la poudre bien sèche. Ses canons sont lents, et ne laissent pas grand-chose à finir."),
            p(5, "C'est elle qui a donné la première gamelle au prisonnier orc. « Un homme qui a faim, ça n'a pas de camp. Un orc non plus. »")),
        who(3, Speaker.ISAURE,
            p("Archiviste de la Tour d'Ivoire, l'académie des mages. Elle a passé vingt ans parmi les registres, et trouvait curieux qu'il en manque toujours les mêmes."),
            p(4, "Le maître de son maître était l'élève de Mal'Karath. Il avait caché une seule page avant qu'on brûle les autres. C'est elle qui mentionnait le désert.")),
        who(3, Speaker.URZAK,
            p("Chef d'un clan des Montagnes Noires. Mal'Karath lui a laissé le choix : marcher sur l'Ouest, ou regarder son clan mourir de faim. Il a marché, jusqu'aux Plaines du Roi."),
            p(5, "Depuis les remparts de Pierre-Grise, il a appelé les siens par leur nom, toute une nuit. Il n'avait plus de voix au matin.")),
        who(4, Speaker.MALKARATH,
            p("L'histoire officielle : un sorcier du Conseil des Arcanes, banni il y a cent ans pour avoir tenté de voler la Pierre de l'Aube."),
            p(4, "La vérité : un archiviste qui a lu la stèle et réclamé qu'on partage la lumière. Le Conseil l'a chassé à l'est du Mont avec deux cents fidèles, en plein hiver. Il fut le seul à en revoir la fin."),
            p(6, "Sur son bâton, sous le Cristal, on a trouvé deux cents noms gravés. Le sien n'y est pas."))));

    public static final Tab FOES = new Tab("Ennemis", List.of(
        foe("slim", "Slimes", "Les sources vidées",
            p("Des masses froides et acides qui remontent des sources. Elles ouvrent toujours la marche."),
            p(1, "Oswin les a reconnues : ce sont les esprits de l'eau, privés de leur lumière. Ils ne chassent pas. Ils cherchent à rentrer chez eux, et ne savent plus où c'est.")),
        foe("goblin", "Gobelins", "Les tribus des Collines Grises",
            p("Rapides, bruyants, jamais seuls. Mal'Karath leur a promis l'or du royaume."),
            p(1, "Ils ne ramassent pourtant pas l'or. Ils ramassent le grain.")),
        foe("wolf", "Loups affamés", "Les meutes des Collines Grises",
            p("Des loups gris, plus maigres que ceux des livres. Ils courent devant la horde et passent d'un bond au-dessus des boucliers."),
            p(1, "Il n'y a plus de gibier à l'est du Mont. Maëlle a laissé la barrière de l'avant-poste ouverte, un soir. Deux d'entre eux dorment maintenant au chenil.")),
        foe("orc", "Orcs", "Les clans des Montagnes Noires",
            p("Un peuple de guerriers et de mineurs, solides sous leur armure de fer brut."),
            p(2, "La plupart n'ont pas choisi cette guerre. Ceux qui ont refusé de marcher, le Cristal les fait marcher quand même.")),
        foe("shaman", "Chamanes gobelins", "Les guérisseurs des tribus",
            p("Coiffe d'os, bâton de bois mort. Autour d'eux, les plaies se referment en pleine marche."),
            p(2, "Leur lumière ne vient pas du Cristal. C'est la leur, le peu qui reste aux gens de l'Est. Chaque soin la fait baisser, et ils le savent.")),
        foe("scorpion", "Scorpions des sables", "Les fouisseurs du désert",
            p("Ils disparaissent sous la route dès qu'on les vise, et ressortent dix pas plus loin."),
            p(3, "Les cartes d'Isaure parlent d'un insecte des vergers, gros comme le pouce, qui aérait la terre. Il a grandi quand il n'y a plus eu que lui.")),
        foe("troll", "Trolls", "Les dormeurs de pierre",
            p("Des géants de roche et de mousse, dont les plaies se referment si on les laisse souffler."),
            p(4, "Ils dormaient sous les marais, bercés par la Pierre. Son chant s'est arrêté. Ils sont de très mauvaise humeur, et très fatigués.")),
        foe("wisp", "Feux follets", "Les âmes des druides",
            p("Des lueurs pâles au ras de l'eau. Une épée passe au travers, une racine aussi."),
            p(4, "Les druides des marais ne dormaient pas : ils écoutaient la Pierre. Depuis qu'elle se tait, ils marchent vers l'endroit où elle chantait. Oswin en a appelé un par son nom. La lueur s'est arrêtée un instant.")),
        foe("skeleton", "Squelettes", "Ceux qui sortent du sol",
            p("La route se soulève, une main en sort, puis une épée. Ils se lèvent là où ils sont tombés, souvent bien après vos premières tours."),
            p(4, "Aux Marécages, ce sont les gardiens des tombes druidiques, réveillés par l'eau noire."),
            p(6, "Sur le Mont, ce sont les exilés. Deux cents personnes mortes de froid dans la neige, à deux jours de marche de la frontière. Mal'Karath ne les commande pas. Il leur a demandé.")),
        foe("shield", "Porte-boucliers", "La garde des clans",
            p("Des pavois forgés dans les portes des mines abandonnées. Flèches et boulets s'y écrasent ; la magie, elle, ne s'arrête pas au fer."),
            p(5, "Ils ne protégeaient pas des armées, mais les convois de vivres. Urzak a porté l'un de ces boucliers pendant neuf ans.")),
        foe("golem", "Golems de lave", "La colère du Mont",
            p("Du basalte qui marche, avec du feu dans les fentes. Brisez-en un, et ses deux moitiés continuent."),
            p(6, "La montagne aussi dormait au son de la Pierre. Quand Edric a rompu le serment, ils se sont assis au bord du cratère, et le lierre a commencé à pousser.")),
        foe("dragon", "Dragons", "Les petits d'Ignaros",
            p("Ils passent au-dessus des soldats et des lianes. Seuls les archers, les mages et les canons les atteignent."),
            p(5, "Aucun serment ne les lie. Ils suivent leur père, simplement, là où il va.")),
        foe("ignaros", "Ignaros", "Le gardien de la Pierre",
            p("Le plus vieil être d'Aldoria. Il veillait sur la Pierre de l'Aube bien avant les rois."),
            p(5, "Il a juré à Aldor d'obéir à celui qui tiendrait la Pierre. Mal'Karath l'a prise. Un dragon ne revient pas sur sa parole, même quand elle le brûle."),
            p(6, "On le voit parfois, le soir, au-dessus des Montagnes Noires. Il ne garde plus rien. Il se promène.")),
        foe("malkarath", "Mal'Karath", "Le porteur du Cristal Noir",
            p("Il marche derrière ses armées, sans se presser. Il appelle les sources vidées à son secours et se cache derrière la lueur du Cristal."),
            p(4, "Il n'a pas toujours voulu éteindre l'aube. Il a d'abord voulu la partager."))));

    /** Onglet du récit : les scènes à revoir. L'article 0 est le prologue, puis un article par chapitre. */
    public static final Tab TALE = new Tab("Récit", List.of(
        place(1, "Prologue", "La source noire", "keep",
            p("Un royaume qui n'a jamais manqué de rien, une source qui devient noire, et un avant-poste oublié sur la route.")),
        place(1, "Chapitre 1", "Forêt d'Aldoria", "portal_forest",
            p("La guerre commence dans le silence des bois. Maëlle et ses Rangers n'ont plus que vous."),
            p(1, "Les gobelins tombés à la lisière portaient des sacs à grain, tous vides.")),
        place(2, "Chapitre 2", "Plaines du Roi", "barracks",
            p("La horde déferle sur les champs. Derrière vous, des familles sur la route."),
            p(2, "Un chef orc a posé sa hache. Il dit que la Pierre prend sa lumière quelque part.")),
        place(3, "Chapitre 3", "Désert Brûlant", "portal_desert",
            p("Isaure cherche une stèle sous les ruines. Il y avait des vergers, ici."),
            p(3, "« La Pierre éclairera l'Ouest. L'Est paiera. » Le roi a ordonné le silence.")),
        place(4, "Chapitre 4", "Marécages Sombres", "mage_tower",
            p("Les trolls se réveillent sur les tombes des druides. Un nom rayé des registres refait surface."),
            p(4, "Mal'Karath voulait partager la lumière. On l'a laissé mourir de froid, avec deux cents autres. Lui n'est pas mort.")),
        place(5, "Chapitre 5", "Forteresse", "castle",
            p("Le roi a dit la vérité à ses soldats. Ils sont restés quand même."),
            p(5, "Edric a promis de défaire le serment d'Aldor. Urzak a promis de venir voir.")),
        place(6, "Chapitre 6", "Mont du Dragon", "ignaros_fly1",
            p("Au sommet : un dragon prisonnier de sa parole, et un homme qui n'a plus rien à perdre."),
            p(6, "La Pierre éclaire désormais les deux versants. Un peu moins fort, et pour tout le monde."))));

    public static final List<Tab> TABS = List.of(REALM, PEOPLE, FOES, TALE);
}
