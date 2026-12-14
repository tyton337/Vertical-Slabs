package com.tyton.vertical_slabs.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;


public class VerticalSlabBlock extends Block implements Waterloggable {
  public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
  public static final BooleanProperty DOUBLE = BooleanProperty.of("double");
  public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
  private static final VoxelShape NORTH_SHAPE = Block.createCuboidShape(0, 0, 0, 16, 16, 8);
  private static final VoxelShape SOUTH_SHAPE = Block.createCuboidShape(0, 0, 8, 16, 16, 16);
  private static final VoxelShape EAST_SHAPE  = Block.createCuboidShape(8, 0, 0, 16, 16, 16);
  private static final VoxelShape WEST_SHAPE  = Block.createCuboidShape(0, 0, 0, 8, 16, 16);
  private final Block base;

  public VerticalSlabBlock(Block base, Settings settings) {
    super(settings);
    this.base = base;
    this.setDefaultState(this.stateManager.getDefaultState()
        .with(FACING, Direction.NORTH)
        .with(DOUBLE, false)
        .with(WATERLOGGED, false));
  }

  public Block getBase() {
    return base;
  }

  @Override
  public MutableText getName() {
    return Text.translatable("block.vertical_slabs.vertical_slab", base.getName());
  }

  @Override
  protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
    builder.add(FACING, DOUBLE, WATERLOGGED);
  }

  @Override
  public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
    if (state.get(DOUBLE)) { return VoxelShapes.fullCube(); }
    return switch (state.get(FACING)) {
      case SOUTH -> SOUTH_SHAPE;
      case EAST -> EAST_SHAPE;
      case WEST -> WEST_SHAPE;
      default -> NORTH_SHAPE;
    };
  }

  @Override
  public boolean hasSidedTransparency(BlockState state) {
    return !state.get(DOUBLE);
  }

  @Override
  public BlockState getPlacementState(ItemPlacementContext ctx) {
    BlockPos pos = ctx.getBlockPos();
    BlockState existing = ctx.getWorld().getBlockState(pos);
    if (existing.isOf(this)) {
      return existing.with(DOUBLE, true).with(WATERLOGGED, false);
    }

    Direction across = ctx.getHorizontalPlayerFacing().rotateYClockwise();
    Vec3d hit = ctx.getHitPos();
    double offset = across.getAxis() == Direction.Axis.X ? hit.x - pos.getX() : hit.z - pos.getZ();
    Direction facing = offset >= 0.5
        ? Direction.from(across.getAxis(), Direction.AxisDirection.POSITIVE)
        : Direction.from(across.getAxis(), Direction.AxisDirection.NEGATIVE);

    boolean water = ctx.getWorld().getFluidState(pos).getFluid() == Fluids.WATER;
    return this.getDefaultState().with(FACING, facing).with(WATERLOGGED, water);
  }

  @Override
  public boolean canReplace(BlockState state, ItemPlacementContext ctx) {
    if (state.get(DOUBLE) || !ctx.getStack().isOf(this.asItem())) { return false; }
    if (!ctx.canReplaceExisting()) { return true; }

    Direction facing = state.get(FACING);
    Direction side = ctx.getSide();
    if (side == facing.getOpposite()) { return true; }
    if (side.getAxis() == facing.getAxis()) { return false; }
    BlockPos pos = ctx.getBlockPos();
    Vec3d hit = ctx.getHitPos();
    double offset = facing.getAxis() == Direction.Axis.X ? hit.x - pos.getX() : hit.z - pos.getZ();
    double towardFacing = (offset - 0.5) * facing.getDirection().offset();
    return towardFacing < 0;
  }

  @Override
  public FluidState getFluidState(BlockState state) {
    return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
  }

  @Override
  public boolean canFillWithFluid(BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
    return !state.get(DOUBLE) && Waterloggable.super.canFillWithFluid(world, pos, state, fluid);
  }

  @Override
  public boolean tryFillWithFluid(WorldAccess world, BlockPos pos, BlockState state, FluidState fluidState) {
    return !state.get(DOUBLE) && Waterloggable.super.tryFillWithFluid(world, pos, state, fluidState);
  }

  @Override
  public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                              WorldAccess world, BlockPos pos, BlockPos neighborPos) {
    if (state.get(WATERLOGGED)) {
      world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
    }
    return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
  }

  @Override
  public boolean canPathfindThrough(BlockState state, BlockView world, BlockPos pos, NavigationType type) {
    return type == NavigationType.WATER && world.getFluidState(pos).isIn(net.minecraft.registry.tag.FluidTags.WATER);
  }

  @Override
  public BlockState rotate(BlockState state, BlockRotation rotation) {
    return state.with(FACING, rotation.rotate(state.get(FACING)));
  }

  @Override
  public BlockState mirror(BlockState state, BlockMirror mirror) {
    return state.rotate(mirror.getRotation(state.get(FACING)));
  }
}
