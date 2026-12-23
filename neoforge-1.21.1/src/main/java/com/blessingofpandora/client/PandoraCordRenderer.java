package com.blessingofpandora.client;

import com.blessingofpandora.BlessingOfPandora;
import com.blessingofpandora.PandoraCordContents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = BlessingOfPandora.MODID, value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class PandoraCordRenderer extends BlockEntityWithoutLevelRenderer
{
    private static final ModelResourceLocation CORD = ModelResourceLocation.standalone(
            ResourceLocation.parse("blessingofpandora:item/pandora_cord_base"));
    private static final float BEAD_OPACITY = 0.85f;
    // Sprite coordinates, clockwise from the strand just left of the knot.
    private static final float[] X = {7, 3.5f, 2.25f, 3.75f, 7.5f, 11.25f, 12.75f};
    private static final float[] Y = {12.5f, 11.25f, 7.5f, 3.75f, 2.25f, 3.75f, 7.5f};

    private static final IClientItemExtensions EXTENSION = new IClientItemExtensions()
    {
        private PandoraCordRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer()
        {
            if (renderer == null) renderer = new PandoraCordRenderer(Minecraft.getInstance());
            return renderer;
        }
    };

    @SubscribeEvent
    public static void registerExtension(RegisterClientExtensionsEvent event)
    {
        event.registerItem(EXTENSION, BlessingOfPandora.PANDORA_CORD.get());
    }

    @SubscribeEvent
    public static void registerModel(ModelEvent.RegisterAdditional event)
    {
        event.register(CORD);
    }

    private PandoraCordRenderer(Minecraft client)
    {
        super(client.getBlockEntityRenderDispatcher(), client.getEntityModels());
    }

    // Keep only detached stacks, never baked models, so resource reloads and model overrides work.
    private record Preview(ItemStack cord, ItemStack[] beads) {}
    private final Preview[] previews = new Preview[4];
    private int nextPreview;
    private boolean rendering;

    private ItemStack[] beads(ItemStack cord)
    {
        for (Preview preview : previews)
            if (preview != null && ItemStack.matches(preview.cord(), cord)) return preview.beads();

        ItemStack[] result = new ItemStack[PandoraCordContents.SIZE];
        for (int i = 0; i < result.length; i++) result[i] = PandoraCordContents.get(cord, i);
        previews[nextPreview] = new Preview(cord.copy(), result);
        nextPreview = (nextPreview + 1) % previews.length;
        return result;
    }

    // The strand shares a draw buffer with other items. Fade only the orbs' own vertices.
    private static final class BeadBuffers implements MultiBufferSource
    {
        private final MultiBufferSource source;
        private VertexConsumer lastTarget;
        private VertexConsumer faded;

        private BeadBuffers(MultiBufferSource source)
        {
            this.source = source;
        }

        @Override
        public VertexConsumer getBuffer(RenderType layer)
        {
            VertexConsumer target = source.getBuffer(layer);
            if (layer != Sheets.translucentCullBlockSheet() && layer != Sheets.translucentItemSheet())
                return target;

            // Reuse the wrapper across all beads drawing into the same buffer, leaving glint untouched.
            if (target != lastTarget)
            {
                lastTarget = target;
                faded = new VertexConsumerWrapper(target)
                {
                    @Override
                    public VertexConsumer setColor(int red, int green, int blue, int alpha)
                    {
                        return super.setColor(red, green, blue, Math.round(alpha * BEAD_OPACITY));
                    }
                };
            }
            return faded;
        }
    }

    @Override
    public void renderByItem(ItemStack cord, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay)
    {
        if (rendering || !PandoraCordContents.isCord(cord)) return;
        rendering = true;
        pose.pushPose();
        try
        {
            Minecraft client = Minecraft.getInstance();
            var renderer = client.getItemRenderer();
            // The parent has already applied the GUI, hand, frame or dropped-item transform.
            pose.translate(0.5f, 0.5f, 0.5f);
            renderer.render(cord, ItemDisplayContext.NONE, false, pose, buffers, light, overlay,
                    client.getModelManager().getModel(CORD));

            var contents = beads(cord);
            BeadBuffers mounted = null;
            for (int i = 0; i < contents.length; i++)
            {
                ItemStack bead = contents[i];
                if (bead.isEmpty() || PandoraCordContents.isCord(bead)) continue;
                if (mounted == null) mounted = new BeadBuffers(buffers);
                pose.pushPose();
                pose.translate(X[i] / 16f - 0.5f, 0.5f - Y[i] / 16f, 0);
                // Both faces protrude slightly beyond the cord, including on the reverse side.
                pose.scale(0.21875f, 0.21875f, 1.25f);
                renderer.renderStatic(bead, ItemDisplayContext.NONE, light, overlay, pose, mounted, client.level, i);
                pose.popPose();
            }
        }
        finally
        {
            pose.popPose();
            rendering = false;
        }
    }
}
