package team.useless.therift.dimension.compat;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.RiftMachineBlock;
import team.useless.therift.dimension.machine.MachineBlockEntity;
import team.useless.therift.dimension.machine.MachineStatus;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade (optional): state and energy of the rift machines. */
public enum DimensionJade implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
    MACHINE;

    /** Found by Jade thanks to the annotation, only if it is installed. */
    @WailaPlugin("therift")
    public static final class Plugin implements IWailaPlugin {
        @Override
        public void register(IWailaCommonRegistration registration) {
            registration.registerBlockDataProvider(MACHINE, MachineBlockEntity.class);
        }

        @Override
        public void registerClient(IWailaClientRegistration registration) {
            registration.registerBlockComponent(MACHINE, RiftMachineBlock.class);
            registration.registerBlockComponent(MACHINE, RiftMachineBlock.Drill.class);
        }
    }

    @Override
    public ResourceLocation getUid() {
        return TheRift.id("machine");
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof MachineBlockEntity machine) {
            data.putInt("energy", machine.energy());
            data.putInt("capacity", machine.capacity());
            data.putInt("status", machine.status().ordinal());
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        final CompoundTag data = accessor.getServerData();
        if (data.contains("capacity")) {
            tooltip.add(MachineStatus.of(data.getInt("status")).text().copy().withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("machine.therift.energy", uc(data.getInt("energy")), uc(data.getInt("capacity")))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    private static String uc(int milli) {
        return String.format(Locale.ROOT, "%.2f", milli / 1000f);
    }
}
