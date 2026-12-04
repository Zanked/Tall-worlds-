package connectedtex;

import connectedtex.client.ClientEvents;
import connectedtex.client.Config;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = "connectedtex", name = "Connected Textures", version = "0.1.0",
        clientSideOnly = true, dependencies = "required-after:mixinbooter")
public class ConnectedTexturesMod {

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Config.init(event.getSuggestedConfigurationFile());
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
    }
}
