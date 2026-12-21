# Crédits et licences des éléments tiers

Pimpr embarque quelques éléments créés par d'autres : des images du domaine public ou créées
avec Gemini pour les thèmes, des pictogrammes, des logos d'applis et des polices. Les tuiles d'icônes, les
widgets et les thèmes « dessinés » sont produits par le code de l'app.

## Images des thèmes

Les fonds d'écran et les images de widgets des thèmes (`app/src/main/res/raw/th_*.webp`)
viennent de collections en accès ouvert : musées (The Met, Art Institute of Chicago,
Rijksmuseum, Cleveland Museum of Art…), NASA, agences fédérales américaines, Wikimedia
Commons, OpenGameArt et Kenney. Elles sont dans le domaine public ou sous licence CC0, sauf
celles du thème Cerise, créées avec Gemini (l'IA de Google).
Elles ont été recadrées, et floutées ou teintées pour les fonds d'accueil. La liste complète,
image par image, avec auteur et source, est dans [docs/CREDITS-IMAGES.md](docs/CREDITS-IMAGES.md).

## Logos d'applis

`app/src/main/res/raw/brands.json` contient des tracés issus de
[Simple Icons](https://github.com/simple-icons/simple-icons) (CC0 1.0). Les logos et les
noms restent des marques de leurs propriétaires respectifs : Pimpr ne s'en sert que pour
désigner l'appli que l'icône ouvre, sans lien ni partenariat avec ces marques.

## Pictogrammes

`app/src/main/res/raw/glyphs.json` contient des tracés issus de
[Material Symbols](https://github.com/google/material-design-icons) (Google),
sous licence Apache 2.0 : <https://www.apache.org/licenses/LICENSE-2.0>.

## Polices

Toutes les polices de `app/src/main/res/font/` sont sous licence SIL Open Font 1.1.
Le texte de licence et la mention de copyright de chacune se trouvent dans
`licenses/fonts/`.

| Police | Fichiers | Licence |
| --- | --- | --- |
| Unbounded | `unbounded_medium.ttf`, `unbounded_bold.ttf` | `unbounded-OFL.txt` |
| Figtree | `figtree_*.ttf` | `figtree-OFL.txt` |
| Abril Fatface | `abril_fatface.ttf` | `abrilfatface-OFL.txt` |
| Fredoka | `fredoka_semibold.ttf` | `fredoka-OFL.txt` |
| Bebas Neue | `bebas_neue.ttf` | `bebasneue-OFL.txt` |
| Playfair Display | `playfair_italic.ttf` | `playfairdisplay-OFL.txt` |
| Comfortaa | `comfortaa_bold.ttf` | `comfortaa-OFL.txt` |
| Caveat | `caveat_bold.ttf` | `caveat-OFL.txt` |
| Monoton | `monoton.ttf` | `monoton-OFL.txt` |
| Orbitron | `orbitron_semibold.ttf` | `orbitron-OFL.txt` |
| Space Mono | `space_mono_bold.ttf` | `spacemono-OFL.txt` |
| Press Start 2P | `press_start.ttf` | `pressstart2p-OFL.txt` |
| Pacifico | `pacifico.ttf` | `pacifico-OFL.txt` |
| Sacramento | `sacramento.ttf` | `sacramento-OFL.txt` |
| Amatic SC | `amatic_bold.ttf` | `amaticsc-OFL.txt` |
| DM Serif Display | `dm_serif.ttf` | `dmserifdisplay-OFL.txt` |
| Marcellus | `marcellus.ttf` | `marcellus-OFL.txt` |
| Righteous | `righteous.ttf` | `righteous-OFL.txt` |
| Bungee | `bungee.ttf` | `bungee-OFL.txt` |
| Silkscreen | `silkscreen.ttf` | `silkscreen-OFL.txt` |

Unbounded, Figtree, Fredoka, Bebas Neue, Caveat et Space Mono ont été réduites aux
caractères latins pour alléger l'app. Toutes les autres
sont les fichiers d'origine distribués par Google Fonts, non modifiés.

## Météo

Les données météo et la recherche de villes viennent d'[Open-Meteo](https://open-meteo.com/),
sous licence CC BY 4.0. Le service est gratuit pour un usage non commercial.
