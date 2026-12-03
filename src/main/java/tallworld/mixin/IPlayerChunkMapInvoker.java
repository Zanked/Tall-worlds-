package tallworld.mixin;

import net.minecraft.server.management.PlayerChunkMap;
import net.minecraft.server.management.PlayerChunkMapEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PlayerChunkMap.class)
public interface IPlayerChunkMapInvoker {
    @Invoker("entryChanged")
    void tallworld$entryChanged(PlayerChunkMapEntry entry);
}
