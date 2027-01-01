package team.useless.therift.dimension.town;

import team.useless.therift.dimension.invasion.Invasion;
import team.useless.therift.dimension.network.TalkPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * One or two sentences when a player speaks to a resident: their request, their introduction, then what they are living at the
 * moment.
 */
final class Talk {
    /** Sentences per situation, and per person; texts: {@code tools/make_town.py}. */
    private static final int LINES = 3;

    private Talk() {
    }

    static void with(ServerPlayer player, Resident resident) {
        final ServerLevel level = player.serverLevel();
        final TownData data = TownData.get(level);
        final TownData.Folk folk = data.folk(resident.folk());
        if (folk == null || Captives.holds(resident)) {
            // behind bars: a few words, always the same
            say(player, resident.folk(), resident.folk() + ".captive");
            return;
        }
        if (folk.id.equals(Roster.CAPTAIN)) {
            Captives.equip(player, data);
        }
        final TownData.Request request = data.request;
        if (request != null && request.folk().equals(folk.id)) {
            final Component wanted = Component.translatable(Town.item(request.item()).getDescriptionId()), paid = Component.translatable(Town.item(request.reward()).getDescriptionId());
            if (Town.give(player, data, folk)) {
                level.playSound(null, resident.blockPosition(), net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1);
                say(player, folk.id, "line.thanks", request.paid(), paid);
            } else {
                say(player, folk.id, "line.asks", request.count(), wanted, request.paid(), paid);
            }
            return;
        }
        if (folk.met.add(player.getUUID())) {
            data.setDirty();
            if (data.freed.contains(folk.id)) {
                say(player, folk.id, folk.id + ".intro_freed");
            } else if (Roster.chief(folk.id)) {
                say(player, folk.id, folk.id + ".intro");
            } else {
                say(player, folk.id, "line.intro_" + (1 + Math.floorMod(folk.id.hashCode(), LINES)));
            }
            return;
        }
        if (folk.id.equals(Roster.CAPTAIN) && !player.isSecondaryUseActive() && Invasion.target() == null) {
            TownView.open(player);
            return;
        }
        final Activity activity = Residents.activity(level, data, folk);
        final String about = switch (activity) {
            case SLEEP -> "sleep";
            case DEFEND -> "defend";
            case SHELTER -> "shelter";
            case REST -> "wounded";
            default -> data.shortage ? "hungry" : data.morale < 30 ? "sad" : null;
        };
        final int pick = 1 + level.random.nextInt(LINES);
        if (about != null) {
            say(player, folk.id, "line." + about + "_" + pick);
        } else if (Roster.chief(folk.id) && level.random.nextInt(3) > 0) {
            say(player, folk.id, folk.id + ".line_" + pick);
        } else {
            say(player, folk.id, "line." + (activity == Activity.WORK ? "job_" + folk.job.id() : activity.id()) + "_" + pick);
        }
    }

    static void say(ServerPlayer player, String folk, String key, Object... args) {
        PacketDistributor.sendToPlayer(player, new TalkPayload(folk, Component.translatable("resident.therift." + key, args)));
    }
}
