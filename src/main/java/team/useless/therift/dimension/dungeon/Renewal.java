package team.useless.therift.dimension.dungeon;

import net.minecraft.nbt.CompoundTag;

/** What a dungeon remembers from one renewal to the next ({@link DungeonRenewal}); saved with its progress. */
public final class Renewal {
    /** World time at which its first boss was seen beaten; 0: not beaten. */
    public long beatenAt;
    /** World time of the last renewal. */
    public long renewedAt;
    /** Blocks being replaced: after a stop halfway, it starts again from the beginning. */
    public boolean renewing;
    /** Asked for by command: due as soon as nobody is near. */
    public boolean forced;
    /** The second boss was beaten before a renewal: the hidden room behind it does not ask for that fight again. */
    public boolean deepOnce;

    public CompoundTag save() {
        final CompoundTag tag = new CompoundTag();
        tag.putLong("beaten_at", beatenAt);
        tag.putLong("renewed_at", renewedAt);
        tag.putBoolean("renewing", renewing);
        tag.putBoolean("forced", forced);
        tag.putBoolean("deep_once", deepOnce);
        return tag;
    }

    public static Renewal load(CompoundTag tag) {
        final Renewal renewal = new Renewal();
        renewal.beatenAt = tag.getLong("beaten_at");
        renewal.renewedAt = tag.getLong("renewed_at");
        renewal.renewing = tag.getBoolean("renewing");
        renewal.forced = tag.getBoolean("forced");
        renewal.deepOnce = tag.getBoolean("deep_once");
        return renewal;
    }
}
