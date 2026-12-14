package com.tyton.vertical_slabs.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.Baker;
import net.minecraft.client.render.model.ModelBakeSettings;
import net.minecraft.client.render.model.UnbakedModel;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;


@Environment(EnvType.CLIENT)
public class VerticalSlabUnbakedModel implements UnbakedModel {
  private final Identifier sourceModelId;
  private final BlockState sourceState;
  private final @Nullable Direction facing;
  private final boolean centered;

  public VerticalSlabUnbakedModel(Identifier sourceModelId, BlockState sourceState, @Nullable Direction facing) {
    this(sourceModelId, sourceState, facing, false);
  }

  public VerticalSlabUnbakedModel(Identifier sourceModelId, BlockState sourceState, @Nullable Direction facing, boolean centered) {
    this.sourceModelId = sourceModelId;
    this.sourceState = sourceState;
    this.facing = facing;
    this.centered = centered;
  }

  @Override
  public Collection<Identifier> getModelDependencies() {
    return List.of(sourceModelId);
  }

  @Override
  public void setParents(Function<Identifier, UnbakedModel> modelLoader) {
    modelLoader.apply(sourceModelId).setParents(modelLoader);
  }

  @Override
  public @Nullable BakedModel bake(Baker baker, Function<SpriteIdentifier, Sprite> textureGetter,
                                   ModelBakeSettings settings, Identifier modelId) {
    BakedModel source = baker.bake(sourceModelId, settings);
    if (source == null || facing == null) { return source; }
    return VerticalSlabBakedModel.create(source, sourceState, facing, centered);
  }
}
