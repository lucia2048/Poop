package poop;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static poop.Poop.*;

@Mod.EventBusSubscriber(modid="poop",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public class Renderers {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(SHOT.get(),ThrownItemRenderer::new);
        e.registerEntityRenderer(PILE.get(),PileRenderer::new);
        e.registerEntityRenderer(PRIMED.get(),GasRenderer::new);
    }
    static class PileRenderer extends EntityRenderer<Pile>{
        final ItemStack tall=new ItemStack(POOP.get()),shortPile=tall.copy();
        PileRenderer(EntityRendererProvider.Context c){super(c);shadowRadius=.28f;shortPile.getOrCreateTag().putInt("CustomModelData",1);}
        public ResourceLocation getTextureLocation(Pile p){return InventoryMenu.BLOCK_ATLAS;}
        public void render(Pile p,float yaw,float partial,PoseStack m,MultiBufferSource buffers,int light){
            m.pushPose();m.translate(0,.5,0);m.mulPose(Axis.YP.rotationDegrees(yaw));
            Minecraft.getInstance().getItemRenderer().renderStatic(p.getEntityData().get(Pile.LOG)?shortPile:tall,ItemDisplayContext.FIXED,light,OverlayTexture.NO_OVERLAY,m,buffers,p.level(),0);
            m.popPose();
        }
    }
    static class GasRenderer extends EntityRenderer<Gas>{
        GasRenderer(EntityRendererProvider.Context c){super(c);shadowRadius=.5f;}
        public ResourceLocation getTextureLocation(Gas p){return InventoryMenu.BLOCK_ATLAS;}
        public void render(Gas p,float yaw,float partial,PoseStack m,MultiBufferSource buffers,int light){
            m.pushPose();m.translate(-.5,0,-.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(GAS.get().defaultBlockState(),m,buffers,light,p.getFuse()/5%2==0?OverlayTexture.pack(OverlayTexture.u(1f),10):OverlayTexture.NO_OVERLAY);
            m.popPose();
        }
    }
}
