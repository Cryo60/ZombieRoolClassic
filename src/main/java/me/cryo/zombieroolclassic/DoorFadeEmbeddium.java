package me.cryo.zombieroolclassic;

import org.embeddedt.embeddium.api.BlockRendererRegistry;

/** Loaded only when the optional Embeddium renderer is present. */
public final class DoorFadeEmbeddium {
    public static void register(){
        BlockRendererRegistry.Renderer hide=(context,random,vertices)->BlockRendererRegistry.RenderResult.OVERRIDE;
        BlockRendererRegistry.instance().registerRenderPopulator((renderers,context)->{if(DoorFade.hidden(context.pos()))renderers.add(hide);});
    }
}
