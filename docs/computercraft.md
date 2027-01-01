# The Rift and CC: Tweaked

The compatibility is optional: without CC: Tweaked, the mod works normally. With CC: Tweaked (tested with
1.120.2; versions 1.121 and later require NeoForge 21.1.265 or newer), four blocks become
peripherals. A computer placed against the block, or linked by a wired modem, reaches it with `peripheral.find` or
`peripheral.wrap`.

All the methods run on the server thread: each call takes at least one tick. Distances are in
blocks, in Overworld equivalent (a distance in the Nether counts x 8). The charge of the cells is in CU (charge
units); rotation energy is in SU·s.

The game does not let a computer change an anchor: it can change neither its access, nor its name, nor its height.
A jump launched by a computer goes through the same checks as the console's button: access to the anchor, cost,
cooldown, free space at the arrival.

## Navigation console: `rift_console`

| Method | Returns |
| --- | --- |
| `getShipId()` | Code of the ship, for example `VSX-6D9A` |
| `getName()` | Name of the ship |
| `getOwner()` | Name of the owner, or `nil` |
| `isOnShip()` | `true` if the console is on a ship (assembled with Sable) |
| `getKnownAnchors()` | List of the learned anchors (see "Anchor record"), with `distance` and `selected` added. A destroyed anchor gives `{ missing = true }` |
| `getSelected()` | Record of the selected anchor, with `distance`, or `nil` |
| `selectAnchor(code)` | `true`, or `false` if the code is not a learned anchor |
| `getCooldown()` | Seconds of cooldown left before the next jump (0 = ready) |
| `getMaxRange()` | Maximum range of a jump (2147483647 if the server sets none) |
| `inspect([code])` | Preview of the jump to the given or selected anchor, without starting anything: `ok`, `reason` and `reasonKey` if impossible, `anchor`, `cost` (CU really withdrawn, since the cells are emptied whole; -1 if unknown), `distance` (-1 if unknown), `range`, `charge` (CU in the cells), `cooldown`, `blocks`, `emitterTier` |
| `canJump([code])` | `true`, or `false` and the reason |
| `jump([code])` | Starts the charge then the jump, like the console's button. `true` if the charge has started, otherwise `false` and the reason |
| `cancel()` | Cancels the charge in progress; `true` if a charge was cancelled |
| `getFleet()` | `dockedTo` (what the ship is docked to), `mother` (docked mothership), `daughters` (names of the docked daughter ships), `linked` (ships linked to this console: `name`, `linked`, `state` = `docked`, `away` or `unloaded`, `dimension`, `distance`) |

An unknown `code` passed to `inspect`, `canJump` or `jump` raises a Lua error. `reasonKey` is the translation key of the
reason, for example `status.therift.cooldown`: it does not change with the language of the server, which makes it
usable in a script.

### Event `rift_jump`

After each successful jump, the computers linked to the ship's console receive:

```
rift_jump, <name of the peripheral>, <code of the anchor>, <name of the anchor>, <arrival dimension>, <distance>, <CU withdrawn from the cells>
```

The event comes right after the jump, when the ship is at its destination.

## Rift generator: `rift_generator`

| Method | Returns |
| --- | --- |
| `isCharging()` | `true` during the rotation charge |
| `getCharge()` | `charging`, `stored` and `required` (SU·s), `fraction` (from 0 to 1) |
| `getTarget()` | Record of the anchor targeted by the charge in progress, or `nil` |
| `getCells()` | `cells` (slots in use), `slots` (12), `charge` and `capacity` (CU) |
| `getSpeed()` | Speed of the shaft in rpm (signed) |

## Anchors: `rift_anchor`

Tier 1 and 2 anchors, mothership anchor and connector anchor. Read only.

| Method | Returns |
| --- | --- |
| `getCode()` | Code of the anchor, for example `RFT-B3XW` |
| `getName()` | Name of the anchor |
| `getTier()` | 1, 2, 3 (mothership) or 4 (connector) |
| `getOwner()` | Name of the owner, or `nil` |
| `getAccessMode()` | `public` or `private` |
| `getHeight()` | Arrival height above the anchor |
| `isOccupied()` | Connector anchor: a ship is docked to it or approaching. Always `false` for the other anchors |
| `getInfo()` | Record of the anchor |

## Flywheel bearing: `flywheel_bearing`

| Method | Returns |
| --- | --- |
| `getStored()` | Stored energy (SU·s) |
| `getCapacity()` | Capacity (SU·s) |
| `getMasses()` | Number of masses counted |
| `isReleasing()` | `true` while giving energy back (redstone signal) |
| `getMaxOutput()` | Maximum output while giving energy back (SU) |

## Anchor record

Table returned by `getKnownAnchors`, `getSelected`, `getTarget` and `getInfo`:
`code`, `name`, `tier`, `kind` (`anchor`, `mothership` or `connector`), `dimension`, `x`, `y`, `z`, `owner`, `access`.

## Test script

To save in a computer placed against the console of a ship (`edit rift`, then `rift`). It prints the state,
jumps to the anchor given as an argument (`rift RFT-XXXX`) if there is one, then waits for the `rift_jump` events.

```lua
local console = peripheral.find("rift_console") or error("No navigation console", 0)
local generator = peripheral.find("rift_generator")

print(("Ship %s (%s)"):format(console.getName(), console.getShipId()))
print("On a ship: " .. tostring(console.isOnShip()))
print("Cooldown: " .. console.getCooldown() .. " s")

print("Learned anchors:")
for _, a in ipairs(console.getKnownAnchors()) do
  if a.missing then
    print("  (anchor gone)")
  else
    print(("  %s %-16s T%d %6d blocks%s"):format(a.code, a.name, a.tier, a.distance, a.selected and "  <" or ""))
  end
end

if generator then
  local cells = generator.getCells()
  print(("Cells: %d/%d, %d/%d CU"):format(cells.cells, cells.slots, cells.charge, cells.capacity))
end

local code = ...
if code then console.selectAnchor(code) end

local info = console.inspect()
if info.ok then
  print(("Jump possible to %s: %d blocks, %d CU"):format(info.anchor, info.distance, info.cost))
else
  print("Jump impossible: " .. tostring(info.reason) .. " [" .. tostring(info.reasonKey) .. "]")
end

if code and info.ok then
  local ok, reason = console.jump()
  print(ok and "Charge started" or ("Refused: " .. tostring(reason)))
  while generator and generator.isCharging() do
    local c = generator.getCharge()
    print(("Charge: %d%%"):format(math.floor(c.fraction * 100)))
    sleep(2)
  end
end

print("Waiting for rift_jump (Ctrl+T to quit)...")
while true do
  local _, side, anchorCode, anchorName, dimension, distance, cost = os.pullEvent("rift_jump")
  print(("Jump successful to %s (%s), %s, %d blocks, %d CU"):format(anchorName, anchorCode, dimension, distance, cost))
end
```
