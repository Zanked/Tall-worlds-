package connectedtex.client;

import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class ClientEvents {

    private static boolean isBlockAtlas(TextureMap map) {
        return "textures".equals(map.getBasePath());
    }

    @SubscribeEvent
    public void onStitchPre(TextureStitchEvent.Pre event) {
        if (isBlockAtlas(event.getMap())) RuleSet.load(event.getMap());
    }

    @SubscribeEvent
    public void onStitchPost(TextureStitchEvent.Post event) {
        if (isBlockAtlas(event.getMap())) RuleSet.get().bindSprites(event.getMap());
    }

    @SubscribeEvent
    public void onModelBake(ModelBakeEvent event) {
        RuleSet.get().wrapModels(event.getModelRegistry());
    }
}
