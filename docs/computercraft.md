# The Rift et CC: Tweaked

La compatibilité est optionnelle : sans CC: Tweaked, le mod fonctionne normalement. Avec CC: Tweaked (testé avec la
1.120.2 ; les versions 1.121 et suivantes exigent NeoForge 21.1.265 ou plus), quatre blocs deviennent des
périphériques. Un ordinateur posé contre le bloc, ou relié par un modem filaire, y accède avec `peripheral.find` ou
`peripheral.wrap`.

Toutes les méthodes s'exécutent sur le fil du serveur : chaque appel prend au moins un tick. Les distances sont en
blocs, en équivalent Overworld (une distance du Nether compte x 8). La charge des cellules est en UC (unités de
charge) ; l'énergie de rotation est en SU·s.

Le jeu ne laisse pas un ordinateur modifier une ancre : il ne peut ni changer son accès, ni son nom, ni sa hauteur.
Un saut lancé par un ordinateur passe par les mêmes contrôles que le bouton de la console : accès de l'ancre, coût,
recharge, espace libre à l'arrivée.

## Console de navigation : `rift_console`

| Méthode | Renvoie |
| --- | --- |
| `getShipId()` | Code du vaisseau, par exemple `VSX-6D9A` |
| `getName()` | Nom du vaisseau |
| `getOwner()` | Nom du propriétaire, ou `nil` |
| `isOnShip()` | `true` si la console est sur un vaisseau (assemblé avec Sable) |
| `getKnownAnchors()` | Liste des ancres apprises (voir « Fiche d'ancre »), avec en plus `distance` et `selected`. Une ancre détruite donne `{ missing = true }` |
| `getSelected()` | Fiche de l'ancre sélectionnée, avec `distance`, ou `nil` |
| `selectAnchor(code)` | `true`, ou `false` si le code n'est pas une ancre apprise |
| `getCooldown()` | Secondes de recharge restantes avant le prochain saut (0 = prêt) |
| `getMaxRange()` | Portée maximale d'un saut (2147483647 si le serveur n'en fixe pas) |
| `inspect([code])` | Aperçu du saut vers l'ancre donnée ou sélectionnée, sans rien lancer : `ok`, `reason` et `reasonKey` si impossible, `anchor`, `cost` (UC vraiment retirées, les cellules se vidant entières ; -1 si inconnu), `distance` (-1 si inconnue), `range`, `charge` (UC dans les cellules), `cooldown`, `blocks`, `emitterTier` |
| `canJump([code])` | `true`, ou `false` et le motif |
| `jump([code])` | Lance la charge puis le saut, comme le bouton de la console. `true` si la charge a commencé, sinon `false` et le motif |
| `cancel()` | Annule la charge en cours ; `true` si une charge a été annulée |
| `getFleet()` | `dockedTo` (ce à quoi le vaisseau est amarré), `mother` (vaisseau-mère amarré), `daughters` (noms des vaisseaux fille amarrés), `linked` (vaisseaux liés à cette console : `name`, `linked`, `state` = `docked`, `away` ou `unloaded`, `dimension`, `distance`) |

Un `code` inconnu passé à `inspect`, `canJump` ou `jump` lève une erreur Lua. `reasonKey` est la clé de traduction du
motif, par exemple `status.therift.cooldown` : elle ne change pas avec la langue du serveur, ce qui la rend
utilisable dans un script.

### Événement `rift_jump`

Après chaque saut réussi, les ordinateurs reliés à la console du vaisseau reçoivent :

```
rift_jump, <nom du périphérique>, <code de l'ancre>, <nom de l'ancre>, <dimension d'arrivée>, <distance>, <UC retirées des cellules>
```

L'événement arrive juste après le saut, quand le vaisseau est à destination.

## Générateur de faille : `rift_generator`

| Méthode | Renvoie |
| --- | --- |
| `isCharging()` | `true` pendant la charge en rotation |
| `getCharge()` | `charging`, `stored` et `required` (SU·s), `fraction` (de 0 à 1) |
| `getTarget()` | Fiche de l'ancre visée par la charge en cours, ou `nil` |
| `getCells()` | `cells` (logements occupés), `slots` (12), `charge` et `capacity` (UC) |
| `getSpeed()` | Vitesse de l'arbre en tr/min (signée) |

## Ancres : `rift_anchor`

Ancres de tier 1 et 2, ancre de vaisseau-mère et ancre connecteur. Lecture seule.

| Méthode | Renvoie |
| --- | --- |
| `getCode()` | Code de l'ancre, par exemple `RFT-B3XW` |
| `getName()` | Nom de l'ancre |
| `getTier()` | 1, 2, 3 (vaisseau-mère) ou 4 (connecteur) |
| `getOwner()` | Nom du propriétaire, ou `nil` |
| `getAccessMode()` | `public` ou `private` |
| `getHeight()` | Hauteur d'arrivée au-dessus de l'ancre |
| `isOccupied()` | Ancre connecteur : un vaisseau y est amarré ou en approche. Toujours `false` pour les autres ancres |
| `getInfo()` | Fiche de l'ancre |

## Palier de volant d'inertie : `flywheel_bearing`

| Méthode | Renvoie |
| --- | --- |
| `getStored()` | Énergie stockée (SU·s) |
| `getCapacity()` | Capacité (SU·s) |
| `getMasses()` | Nombre de masses comptées |
| `isReleasing()` | `true` pendant la restitution (signal redstone) |
| `getMaxOutput()` | Puissance de sortie maximale en restitution (SU) |

## Fiche d'ancre

Table renvoyée par `getKnownAnchors`, `getSelected`, `getTarget` et `getInfo` :
`code`, `name`, `tier`, `kind` (`anchor`, `mothership` ou `connector`), `dimension`, `x`, `y`, `z`, `owner`, `access`.

## Script de test

À enregistrer dans un ordinateur posé contre la console d'un vaisseau (`edit rift`, puis `rift`). Il affiche l'état,
saute vers l'ancre donnée en argument (`rift RFT-XXXX`) si elle est indiquée, puis attend les événements `rift_jump`.

```lua
local console = peripheral.find("rift_console") or error("Aucune console de navigation", 0)
local generator = peripheral.find("rift_generator")

print(("Vaisseau %s (%s)"):format(console.getName(), console.getShipId()))
print("Sur un vaisseau : " .. tostring(console.isOnShip()))
print("Recharge : " .. console.getCooldown() .. " s")

print("Ancres apprises :")
for _, a in ipairs(console.getKnownAnchors()) do
  if a.missing then
    print("  (ancre disparue)")
  else
    print(("  %s %-16s T%d %6d blocs%s"):format(a.code, a.name, a.tier, a.distance, a.selected and "  <" or ""))
  end
end

if generator then
  local cells = generator.getCells()
  print(("Cellules : %d/%d, %d/%d UC"):format(cells.cells, cells.slots, cells.charge, cells.capacity))
end

local code = ...
if code then console.selectAnchor(code) end

local info = console.inspect()
if info.ok then
  print(("Saut possible vers %s : %d blocs, %d UC"):format(info.anchor, info.distance, info.cost))
else
  print("Saut impossible : " .. tostring(info.reason) .. " [" .. tostring(info.reasonKey) .. "]")
end

if code and info.ok then
  local ok, reason = console.jump()
  print(ok and "Charge lancée" or ("Refusé : " .. tostring(reason)))
  while generator and generator.isCharging() do
    local c = generator.getCharge()
    print(("Charge : %d %%"):format(math.floor(c.fraction * 100)))
    sleep(2)
  end
end

print("En attente de rift_jump (Ctrl+T pour quitter)...")
while true do
  local _, side, anchorCode, anchorName, dimension, distance, cost = os.pullEvent("rift_jump")
  print(("Saut réussi vers %s (%s), %s, %d blocs, %d UC"):format(anchorName, anchorCode, dimension, distance, cost))
end
```
