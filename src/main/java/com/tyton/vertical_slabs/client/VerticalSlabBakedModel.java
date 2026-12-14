package com.tyton.vertical_slabs.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;


@Environment(EnvType.CLIENT)
public class VerticalSlabBakedModel implements BakedModel {
  private static final float EPS = 1.0E-4F;

  private final Map<Direction, List<BakedQuad>> culledQuads;
  private final List<BakedQuad> unculledQuads;
  private final BakedModel source;

  private VerticalSlabBakedModel(Map<Direction, List<BakedQuad>> culledQuads, List<BakedQuad> unculledQuads, BakedModel source) {
    this.culledQuads = culledQuads;
    this.unculledQuads = unculledQuads;
    this.source = source;
  }

  public static VerticalSlabBakedModel create(BakedModel source, BlockState sourceState, Direction facing) {
    return create(source, sourceState, facing, false);
  }

  public static VerticalSlabBakedModel create(BakedModel source, BlockState sourceState, Direction facing, boolean centered) {
    Map<Direction, List<BakedQuad>> culled = new EnumMap<>(Direction.class);
    List<BakedQuad> unculled = new ArrayList<>();
    Direction inner = facing.getOpposite();

    for (Direction dir : Direction.values()) {
      List<BakedQuad> out = new ArrayList<>();
      for (BakedQuad quad : source.getQuads(sourceState, dir, Random.create(42L))) {
        BakedQuad clipped = clip(quad, facing);
        if (clipped == null) { continue; }
        if (centered) { clipped = centerQuad(clipped, facing); }
        if (dir == inner) { unculled.add(clipped); }
        else { out.add(clipped); }
      }
      culled.put(dir, List.copyOf(out));
    }
    for (BakedQuad quad : source.getQuads(sourceState, null, Random.create(42L))) {
      BakedQuad clipped = clip(quad, facing);
      if (clipped == null) { continue; }
      if (centered) { clipped = centerQuad(clipped, facing); }
      unculled.add(clipped);
    }
    return new VerticalSlabBakedModel(culled, List.copyOf(unculled), source);
  }

  private static @Nullable BakedQuad clip(BakedQuad quad, Direction facing) {
    int[] data = quad.getVertexData();
    int stride = data.length / 4;
    int axis = facing.getAxis() == Direction.Axis.X ? 0 : 2;
    float lo = facing.getDirection() == Direction.AxisDirection.NEGATIVE ? 0.0F : 0.5F;
    float hi = lo + 0.5F;
    float[][] pos = new float[4][3];
    float[][] uv = new float[4][2];
    boolean[] outside = new boolean[4];
    int outsideCount = 0;
    for (int v = 0; v < 4; v++) {
      int o = v * stride;
      pos[v][0] = Float.intBitsToFloat(data[o]);
      pos[v][1] = Float.intBitsToFloat(data[o + 1]);
      pos[v][2] = Float.intBitsToFloat(data[o + 2]);
      uv[v][0] = Float.intBitsToFloat(data[o + 4]);
      uv[v][1] = Float.intBitsToFloat(data[o + 5]);
      float c = pos[v][axis];
      if (c < lo - EPS || c > hi + EPS) {
        outside[v] = true;
        outsideCount++;
      }
    }
    if (outsideCount == 0) { return quad; }

    int[] out = data.clone();
    if (outsideCount == 4) {
      if (quad.getFace() != facing.getOpposite()) { return null; }
      for (int v = 0; v < 4; v++) {
        out[v * stride + axis] = Float.floatToRawIntBits(clamp(pos[v][axis], lo, hi));
      }
      return new BakedQuad(out, quad.getColorIndex(), quad.getFace(), quad.getSprite(), quad.hasShade());
    }

    float[] e1 = sub(pos[1], pos[0]);
    float[] e2 = sub(pos[3], pos[0]);
    float a = dot(e1, e1), b = dot(e1, e2), c = dot(e2, e2);
    float det = a * c - b * b;
    if (Math.abs(det) < 1.0E-9F) { return null; }

    for (int v = 0; v < 4; v++) {
      if (!outside[v]) { continue; }
      float[] p = pos[v].clone();
      p[axis] = clamp(p[axis], lo, hi);
      float[] d = sub(p, pos[0]);
      float d1 = dot(d, e1), d2 = dot(d, e2);
      float s = (c * d1 - b * d2) / det;
      float t = (a * d2 - b * d1) / det;
      float u = uv[0][0] + s * (uv[1][0] - uv[0][0]) + t * (uv[3][0] - uv[0][0]);
      float w = uv[0][1] + s * (uv[1][1] - uv[0][1]) + t * (uv[3][1] - uv[0][1]);
      int o = v * stride;
      out[o + axis] = Float.floatToRawIntBits(p[axis]);
      out[o + 4] = Float.floatToRawIntBits(u);
      out[o + 5] = Float.floatToRawIntBits(w);
    }
    return new BakedQuad(out, quad.getColorIndex(), quad.getFace(), quad.getSprite(), quad.hasShade());
  }

  private static BakedQuad centerQuad(BakedQuad quad, Direction facing) {
    int[] out = quad.getVertexData().clone();
    int stride = out.length / 4;
    int axis = facing.getAxis() == Direction.Axis.X ? 0 : 2;
    float shift = -0.25F * facing.getDirection().offset();
    for (int v = 0; v < 4; v++) {
      int o = v * stride + axis;
      out[o] = Float.floatToRawIntBits(Float.intBitsToFloat(out[o]) + shift);
    }
    return new BakedQuad(out, quad.getColorIndex(), quad.getFace(), quad.getSprite(), quad.hasShade());
  }

  private static float clamp(float v, float lo, float hi) {
    return Math.max(lo, Math.min(hi, v));
  }

  private static float[] sub(float[] x, float[] y) {
    return new float[]{x[0] - y[0], x[1] - y[1], x[2] - y[2]};
  }

  private static float dot(float[] x, float[] y) {
    return x[0] * y[0] + x[1] * y[1] + x[2] * y[2];
  }

  @Override
  public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction face, Random random) {
    return face == null ? unculledQuads : culledQuads.get(face);
  }

  @Override
  public boolean useAmbientOcclusion() {
    return source.useAmbientOcclusion();
  }

  @Override
  public boolean hasDepth() {
    return true;
  }

  @Override
  public boolean isSideLit() {
    return source.isSideLit();
  }

  @Override
  public boolean isBuiltin() {
    return false;
  }

  @Override
  public Sprite getParticleSprite() {
    return source.getParticleSprite();
  }

  @Override
  public ModelTransformation getTransformation() {
    return source.getTransformation();
  }

  @Override
  public ModelOverrideList getOverrides() {
    return ModelOverrideList.EMPTY;
  }
}
