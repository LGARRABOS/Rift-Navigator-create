package fr.luc.therift.navigation.content;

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
 * Entite de bloc de l'emetteur. Elle permet au generateur de trouver l'emetteur parmi les entites de bloc du
 * vaisseau, et porte l'etat de l'eclair affiche devant lui (charge en cours, faille ouverte). Le serveur
 * rafraichit cet etat chaque seconde ; sans nouvelle depuis 2,5 s, le client eteint l'eclair.
 */
public class RiftEmitterBlockEntity extends BlockEntity {

    public static final int BEAM_OFF = 0;
    public static final int BEAM_CHARGING = 1;
    public static final int BEAM_RIFT = 2;

    private int beamMode;
    private float beamProgress;
    private int beamColor = 0xB44CFF;
    /** Longueur du rayon en mode faille (jusqu'au plan de la faille), en blocs. */
    private float beamLength = 9f;
    private int pulse;
    /** Cote client : heure (ticks du monde) de la derniere mise a jour recue. */
    private long lastUpdate;
    /** Cote client : avancement affiche, qui rejoint doucement {@link #beamProgress}. */
    private float shownProgress;
    /** Cote client : angle du cristal (degres) et heure de la derniere image, pour une rotation sans saut. */
    private float crystalAngle;
    private float crystalTime = -1;

    public RiftEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.EMITTER_BE.get(), pos, state);
    }

    /** Tier du bloc (1 a 3). */
    public int tier() {
        return getBlockState().getBlock() instanceof RiftEmitterBlock block ? block.tier() : 1;
    }

    public Direction facing() {
        return getBlockState().getValue(RiftEmitterBlock.FACING);
    }

    /** Cote serveur : etat de l'eclair, envoye aux clients. */
    public void setBeam(int mode, float progress, int color) {
        setBeam(mode, progress, color, beamLength);
    }

    /** Cote serveur : etat de l'eclair et longueur du rayon (mode faille). */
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
     * Cote client, appele a chaque image : fait avancer l'angle du cristal a la vitesse donnee (degres par tick)
     * depuis l'image precedente et le renvoie. La vitesse peut changer sans que le cristal saute.
     */
    public float advanceCrystal(float time, float degreesPerTick) {
        if (crystalTime >= 0 && time > crystalTime) {
            crystalAngle = (crystalAngle + (time - crystalTime) * degreesPerTick) % 360f;
        }
        crystalTime = time;
        return crystalAngle;
    }

    /** Cote client, appele a chaque image : avancement lisse entre deux mises a jour. */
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
