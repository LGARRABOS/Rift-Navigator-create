package team.useless.therift.navigation.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of the emitter. It lets the generator find the emitter among the ship's block entities, and carries the
 * state of the beam shown in front of it (charge in progress, rift open). The server refreshes this state every second;
 * without news for 2.5 s, the client turns the beam off.
 */
public class RiftEmitterBlockEntity extends BlockEntity {

    public static final int BEAM_OFF = 0;
    public static final int BEAM_CHARGING = 1;
    public static final int BEAM_RIFT = 2;

    private int beamMode;
    private float beamProgress;
    private int beamColor = 0xB44CFF;
    /** Length of the beam in rift mode (up to the plane of the rift), in blocks. */
    private float beamLength = 9f;
    private int pulse;
    /** Client side: time (world ticks) of the last update received. */
    private long lastUpdate;
    /** Client side: progress shown, which gently catches up with {@link #beamProgress}. */
    private float shownProgress;
    /** Client side: angle of the crystal (degrees) and time of the last frame, for a rotation without jumps. */
    private float crystalAngle;
    private float crystalTime = -1;

    public RiftEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.EMITTER_BE.get(), pos, state);
    }

    /** Tier of the block (1 to 3). */
    public int tier() {
        return getBlockState().getBlock() instanceof RiftEmitterBlock block ? block.tier() : 1;
    }

    public Direction facing() {
        return getBlockState().getValue(RiftEmitterBlock.FACING);
    }

    /** Server side: state of the beam, sent to clients. */
    public void setBeam(int mode, float progress, int color) {
        setBeam(mode, progress, color, beamLength);
    }

    /** Server side: state of the beam and length of the ray (rift mode). */
    public void setBeam(int mode, float progress, int color, float length) {
        if (level == null || level.isClientSide) {
            return;
        }
        beamMode = mode;
        beamProgress = progress;
        beamColor = color;
        beamLength = length;
        pulse++;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public int beamMode() {
        if (level == null || level.getGameTime() - lastUpdate > 50) {
            return BEAM_OFF;
        }
        return beamMode;
    }

    public int beamColor() {
        return beamColor;
    }

    public float beamLength() {
        return beamLength;
    }

    /**
     * Client side, called every frame: moves the crystal's angle at the given speed (degrees per tick) since the
     * previous frame and returns it. The speed can change without the crystal jumping.
     */
    public float advanceCrystal(float time, float degreesPerTick) {
        if (crystalTime >= 0 && time > crystalTime) {
            crystalAngle = (crystalAngle + (time - crystalTime) * degreesPerTick) % 360f;
        }
        crystalTime = time;
        return crystalAngle;
    }

    /** Client side, called every frame: progress smoothed between two updates. */
    public float shownProgress(float partialTick) {
        shownProgress += (beamProgress - shownProgress) * 0.02f;
        return shownProgress;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        final CompoundTag tag = new CompoundTag();
        tag.putInt("beamMode", beamMode);
        tag.putFloat("beamProgress", beamProgress);
        tag.putInt("beamColor", beamColor);
        tag.putFloat("beamLength", beamLength);
        tag.putInt("pulse", pulse);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        readBeam(tag);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet,
                             HolderLookup.Provider registries) {
        readBeam(packet.getTag());
    }

    private void readBeam(CompoundTag tag) {
        final int mode = tag.getInt("beamMode");
        if (mode != BEAM_OFF && beamMode() == BEAM_OFF) {
            shownProgress = 0;
        }
        beamMode = mode;
        beamProgress = tag.getFloat("beamProgress");
        beamColor = tag.contains("beamColor") ? tag.getInt("beamColor") : 0xB44CFF;
        beamLength = tag.contains("beamLength") ? tag.getFloat("beamLength") : 9f;
        lastUpdate = level != null ? level.getGameTime() : 0;
    }
}
