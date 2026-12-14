package com.tyton.vertical_slabs.mixin;

import com.tyton.vertical_slabs.block.VerticalSlabBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.registry.tag.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class BlockStateTagMixin {
  @Shadow
  public abstract Block getBlock();

  @Inject(method = "isIn(Lnet/minecraft/registry/tag/TagKey;)Z", at = @At("RETURN"), cancellable = true)
  private void vertical_slabs$inheritToolTags(TagKey<Block> tag, CallbackInfoReturnable<Boolean> cir) {
    if (cir.getReturnValueZ()) { return; }
    if (!(getBlock() instanceof VerticalSlabBlock vertical)) { return; }

    String path = tag.id().getPath();
    if (path.startsWith("mineable/") || path.startsWith("needs_")) {
      cir.setReturnValue(vertical.getBase().getDefaultState().isIn(tag));
    }
  }
}
