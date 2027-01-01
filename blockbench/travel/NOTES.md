# Movement models

- `rift_glider_worn`: worn above the head; origin (8, 0, 8) = point held by the hands, the wing is 20 px higher; wingspan 44 px (2.75 blocks)
- `pose_preview_player`: preview only: arms raised at -170° (X), legs at +8° / -8°
- `rift_grapple`: item held in hand, pointing north; displays to be adjusted in game
- `rift_grapple_hook`: launched hook (entity), centred on (8, 8, 8), tip to the north; the energy line is drawn by the code between the hand and the hook
- `rift_gate_stone`: cube of the arch
- `rift_gate_stone_cracked`: cube of the arch
- `rift_gate_stone_mossy`: cube of the arch
- `rift_gate_stone_lit`: repaired pillar: luminous strip front and back
- `rift_gate_keystone`: keystone: rune that lights up when the gate is powered
- `rift_gate_arch`: corner of the arch (left; mirrored by the blockstate), veil in the hollow if powered
- `rift_gate_arch_active`: corner of the arch (left; mirrored by the blockstate), veil in the hollow if powered
- `rift_gate_veil`: energy veil (like the Nether portal), translucent, no collision
- `rift_gate_socle`: energy base at the foot of the gate
- `rift_gate_socle_active`: energy base at the foot of the gate

## Rift gate (5 x 7 arch, facing north)

Repaired (x from 0 to 4, y from 0 to 6):

- rift_gate_stone at (0, 0)
- rift_gate_stone at (1, 0)
- rift_gate_socle_active at (2, 0)
- rift_gate_stone at (3, 0)
- rift_gate_stone at (4, 0)
- rift_gate_stone_lit at (0, 1)
- rift_gate_stone_lit at (4, 1)
- rift_gate_stone at (0, 2)
- rift_gate_stone at (4, 2)
- rift_gate_stone_lit at (0, 3)
- rift_gate_stone_lit at (4, 3)
- rift_gate_stone at (0, 4)
- rift_gate_stone at (4, 4)
- rift_gate_stone_lit at (0, 5)
- rift_gate_stone_lit at (4, 5)
- rift_gate_arch_active at (1, 5)
- rift_gate_arch_active at (3, 5) (mirrored)
- rift_gate_stone at (0, 6)
- rift_gate_stone at (1, 6)
- rift_gate_keystone at (2, 6)
- rift_gate_stone at (3, 6)
- rift_gate_stone at (4, 6)
- rift_gate_veil at (1, 1)
- rift_gate_veil at (2, 1)
- rift_gate_veil at (3, 1)
- rift_gate_veil at (1, 2)
- rift_gate_veil at (2, 2)
- rift_gate_veil at (3, 2)
- rift_gate_veil at (1, 3)
- rift_gate_veil at (2, 3)
- rift_gate_veil at (3, 3)
- rift_gate_veil at (1, 4)
- rift_gate_veil at (2, 4)
- rift_gate_veil at (3, 4)
- rift_gate_veil at (2, 5)

Ruined:

- rift_gate_stone_mossy at (0, 0)
- rift_gate_stone_cracked at (1, 0)
- rift_gate_socle at (2, 0)
- rift_gate_stone_cracked at (3, 0)
- rift_gate_stone_mossy at (4, 0)
- rift_gate_stone at (0, 1)
- rift_gate_stone at (4, 1)
- rift_gate_stone_cracked at (0, 2)
- rift_gate_stone_cracked at (4, 2)
- rift_gate_stone at (0, 3)
- rift_gate_stone_mossy at (0, 4)
- rift_gate_stone at (0, 5)
- rift_gate_arch at (1, 5)
- rift_gate_stone at (0, 6)
- rift_gate_stone at (1, 6)
- rift_gate_keystone at (2, 6)
- rift_gate_stone_mossy at (5, 0, -1)

## Natural rift

No Blockbench model: it is a vertical `RiftEntity` (renderer `RiftRenderer`), like the rifts of the ships. Settings proposed from the concept: about 3 x 5 blocks, black inside dotted with white shards, pale pink edge (#ffd2ff), purple particles (#be64ff) that turn around it and are sucked towards the centre, ground around stained with rift dirt.
