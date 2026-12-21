"""Le catalogue des thèmes à images : textes, mots-clés et réglages de recadrage.

Clés facultatives : dir, focus (x, y de 0 à 1 pour le recadrage du verrouillage), home
("soft" flou teinté, "dim" assombri, "veil" voilé, "same"), dark, main/card/onCard/card2/
onCard2/accent/tiles/base (couleurs imposées, 0xRRGGBB), widgets (ordre des images),
wfocus, pixel, tile, shape, corner, ornament, caption, featured, credit, kit (thème créé
avec son kit complet : fond d'accueil, texture, tuiles et icônes dessinées).
"""

def t(id, name, tagline, cat, tags, font, quote, **kw):
    return dict(id=id, name=name, tagline=tagline, cat=cat, tags=tags, font=font, quote=quote, **kw)

THEMES = [
    t("cerise", "Cerise", "Cerises brillantes, lin crème et ruban de satin", "AESTHETIC",
      "rouge cerise fruit bordeaux crème vintage coquette amour", "abril",
      "Juteuse, sucrée, irrésistible.", quoteFont="playfair", ornament="favorite", recipe=1, featured=True, kit=True,
      dark=False, main=0x9B2226, base=0xF3E9DD, card2=0xF5ECE2, accent=0x7A1B1F, wfocus={"w4": (0.2, 0.5)}),
]
