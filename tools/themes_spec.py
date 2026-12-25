"""Le catalogue des thèmes à images : textes, mots-clés et réglages de recadrage.

Clés facultatives : dir, focus (x, y de 0 à 1 pour le recadrage du verrouillage), home
("soft" flou teinté, "dim" assombri, "veil" voilé, "same"), dark, main/card/onCard/card2/
onCard2/accent/tiles/base (couleurs imposées, 0xRRGGBB), widgets (ordre des images),
wfocus, grain, pixel, tile, shape, corner, ornament, caption, featured, credit, kit (thème créé
avec son kit complet : fond d'accueil, texture, tuiles et icônes dessinées).
"""

def t(id, name, tagline, cat, tags, font, quote, **kw):
    return dict(id=id, name=name, tagline=tagline, cat=cat, tags=tags, font=font, quote=quote, **kw)

THEMES = [
    t("cerise", "Cerise", "Cerises brillantes, lin crème et ruban de satin", "AESTHETIC",
      "rouge cerise fruit bordeaux crème vintage coquette amour", "abril",
      "Juteuse, sucrée, irrésistible.", quoteFont="playfair", ornament="favorite", recipe=1, featured=True, kit=True,
      dark=False, main=0x9B2226, base=0xF3E9DD, card2=0xF5ECE2, accent=0x7A1B1F, wfocus={"w4": (0.2, 0.5)}),

    t("ballet", "Ballet", "Pointes en satin, tulle poudré et perles", "AESTHETIC",
      "rose danse danseuse satin perles nœud coquette balletcore ivoire", "playfair",
      "Un pas, puis toute la grâce.", quoteFont="sacramento", ornament="auto_awesome", recipe=3, kit=True, featured=True,
      dark=False, main=0xB9677A, base=0xFAF1EE, card2=0xFAF1EE, accent=0x9A4A5E),
    t("rose-noire", "Rose noire", "Roses sombres, dentelle et verre grenat", "AESTHETIC",
      "gothique noir prune bordeaux grenat rose dentelle romantique sombre", "abril",
      "Belle, même à minuit.", ornament="favorite", recipe=2, grain=0.6, kit=True,
      dark=True, main=0x7A1F3D, base=0x2A1420, card=0x5C1A33, card2=0xF0E4E2, accent=0xC98A9B),

    t("lavande", "Lavande", "Un matin de Provence, lin lavé et brins séchés", "NATURE",
      "violet mauve provence fleur été lin savon calme", "marcellus",
      "Respire, l'été est là.", quoteFont="caveat", ornament="local_florist", recipe=0, kit=True,
      dark=False, main=0x6F5CA8, base=0xF3EEE8, card2=0xF3EEE8, accent=0x4B3B78),
    t("foret", "Forêt", "Mousse, fougères et champignons après la pluie", "NATURE",
      "vert champignon mousse bois automne cottagecore fougère nature", "dmserif",
      "Marche doucement, la mousse écoute.", quoteFont="caveat", ornament="foggy", recipe=1, kit=True, featured=True,
      dark=True, main=0x5B7037, base=0x22372A, card=0x33502F, card2=0xEFE8D8, accent=0xB4412E),

    t("riviera", "Riviera", "Citrons, faïence peinte et bois bleu", "LANDSCAPE",
      "citron jaune bleu méditerranée italie été vacances mer faïence", "righteous",
      "Le soleil se boit frais.", quoteFont="pacifico", ornament="sunny", recipe=3, kit=True, featured=True,
      dark=False, main=0x2F5DA8, base=0xFAF6EC, card2=0xFAF6EC, accent=0xF2C230),
    t("coquillage", "Coquillage", "Nacre, sable rosé et écume du matin", "LANDSCAPE",
      "plage mer sable corail pêche nacre perle été", "marcellus",
      "Écoute, la mer est dedans.", quoteFont="sacramento", ornament="water_drop", recipe=2, kit=True,
      dark=False, main=0xC46A50, base=0xF7EAE0, card2=0xF7EAE0, accent=0xA9C9C8),
    t("chalet", "Chalet", "Laine rouge, chocolat chaud et neige dehors", "LANDSCAPE",
      "hiver noël montagne neige rouge vert sapin laine cocon", "dmserif",
      "Encore une tasse, il neige.", quoteFont="caveat", ornament="weather_snowy", recipe=1, kit=True,
      dark=True, main=0xB3322E, base=0x2F4A3A, card=0x8E2A27, card2=0xF6F1E9, accent=0xB98550),
    t("desert", "Désert", "Dunes dorées, terre cuite et cactus en fleurs", "LANDSCAPE",
      "sable dune cactus terracotta orange oasis soleil bohème", "righteous",
      "Même le sable fleurit.", quoteFont="caveat", ornament="sunny", recipe=0, kit=True,
      dark=False, main=0xB55A35, base=0xF5E8D6, card2=0xF5E8D6, accent=0x5F7355),

    t("chatons", "Chatons", "Un petit chat roux, une pelote et du soleil", "ANIMALS",
      "chat chaton roux animaux mignon laine doux miel", "fredoka",
      "Une sieste, et tout va mieux.", quoteFont="caveat", ornament="pets", recipe=1, kit=True, featured=True,
      dark=False, main=0xAA7727, base=0xF6F1EA, card2=0xF6F1EA, accent=0x624518),
    t("abeille", "Abeille", "Miel doré, bourdon duveteux et marguerites", "ANIMALS",
      "miel jaune abeille bourdon fleur ruche jardin mignon", "fredoka",
      "Butine ta journée.", quoteFont="caveat", ornament="local_florist", recipe=4, kit=True,
      dark=False, main=0xB8761A, base=0xFBF3E0, card2=0xFBF3E0, accent=0x4B2E17),

    t("nounours", "Nounours", "Peluche bouclée, dînette et nuages en feutre", "CUTE",
      "ours peluche mignon kawaii rose bleu doux enfance", "fredoka",
      "Un câlin et ça repart.", quoteFont="caveat", ornament="cruelty_free", recipe=1, kit=True, featured=True,
      dark=False, main=0xA8744A, base=0xFBF2E9, card2=0xFBF2E9, accent=0xEE9DAE),

    t("matcha", "Matcha", "Thé vert mousseux, grès et bambou", "JAPAN",
      "thé vert japon bambou calme zen céramique café", "marcellus",
      "Doucement, le thé infuse.", quoteFont="playfair", ornament="local_cafe", recipe=0, kit=True, featured=True,
      dark=False, main=0x5F7D38, base=0xF4F0E2, card2=0xF4F0E2, accent=0xC9A66B),
    t("sakura", "Sakura", "Cerisiers en fleurs, laque rouge et papier washi", "JAPAN",
      "cerisier japon rose rouge printemps fleur kyoto pétales", "dmserif",
      "Tout fleurit à son heure.", quoteFont="playfair", ornament="filter_vintage", recipe=2, kit=True,
      dark=False, main=0xB8323F, base=0xFBF1EF, card2=0xFBF1EF, accent=0xEFA9BC),

    t("arcade", "Arcade", "Bornes rétro, joystick et jetons dorés", "GAMING",
      "jeu gaming rétro violet rose console années80 manette", "bungee",
      "Encore une partie.", quoteFont="righteous", ornament="sports_esports", recipe=3, kit=True, featured=True,
      dark=True, main=0x5B3FA0, base=0x221A44, card=0x4B3390, card2=0xF7F0FA, accent=0xF0508C),
    t("quete", "Quête", "Potions, coffre au trésor et cuir ancien", "GAMING",
      "jeu gaming aventure fantasy médiéval potion épée rpg trésor", "dmserif",
      "L'aventure commence ici.", quoteFont="marcellus", ornament="shield", recipe=1, kit=True,
      dark=True, main=0x7A4A2B, base=0x3A2416, card=0x24573F, card2=0xF2E6CB, accent=0xD6A544),

    t("minuit", "Minuit", "Velours nuit, lune et étoiles en laiton", "COSMOS",
      "nuit lune étoiles bleu or céleste astronomie velours", "abril",
      "La nuit porte des étoiles.", ornament="clear_night", recipe=2, kit=True, featured=True,
      dark=True, main=0x2F3F7A, base=0x1B2447, card=0x263263, card2=0xF1E8D6, accent=0xD9B25F),
    t("planete", "Planète", "Mondes en verre soufflé et petite fusée", "COSMOS",
      "espace planète fusée étoiles violet corail galaxie astronaute", "orbitron",
      "Prochaine escale : ailleurs.", quoteFont="comfortaa", ornament="auto_awesome", recipe=3, kit=True,
      dark=True, main=0x6C4BB6, base=0x1D1B45, card=0x4F379A, card2=0xF1ECFA, accent=0xF28C7A),

    t("atelier", "Atelier", "Peinture épaisse, pinceaux et toile de lin", "ART",
      "peinture art pinceau bleu rouge couleurs artiste toile", "abril",
      "Commence par une tache.", quoteFont="caveat", ornament="palette", recipe=4, kit=True, featured=True,
      dark=False, main=0x2E56A6, base=0xF6F0E4, card2=0xF6F0E4, accent=0xDD5136),

    t("macaron", "Macaron", "Pâtisserie parisienne aux couleurs de dragée", "PASTEL",
      "pastel gâteau rose menthe lilas paris sucre gourmand", "pacifico",
      "Une douceur avant tout.", quoteFont="playfair", ornament="favorite", recipe=0, kit=True, featured=True,
      dark=False, main=0xC75B7A, base=0xFDF6EE, card2=0xFDF6EE, accent=0xA8D5BA),

    t("galet", "Galet", "Pierre polie, plâtre clair et une seule branche", "MINIMAL",
      "minimaliste gris beige épuré zen pierre sobre neutre", "figtree",
      "Moins, mais mieux.", quoteFont="marcellus", ornament="circle", recipe=2, kit=True, featured=True,
      dark=False, main=0x3B3C3D, base=0xF3F0EA, card=0x55534F, card2=0xF3F0EA, accent=0xC08F7C),

    t("vinyle", "Vinyle", "Salon des années 70, velours côtelé et disques", "NEON",
      "rétro vintage musique orange années70 disque marron groovy", "righteous",
      "Remets la face B.", quoteFont="pacifico", ornament="music_note", recipe=3, kit=True,
      dark=True, main=0xD9682B, base=0x4A2A1B, card=0xB8521F, card2=0xF5E9D3, accent=0xE0A83A),
    t("disco", "Disco", "Boule à facettes et néons fuchsia", "NEON",
      "néon fuchsia cyan violet fête danse nuit paillettes", "monoton",
      "La nuit t'appartient.", quoteFont="righteous", ornament="bolt", recipe=1, kit=True, featured=True,
      dark=True, main=0x7A3CF0, base=0x1C1238, card=0x4A2398, card2=0xF5EDFC, accent=0xFF3FA4),
]
