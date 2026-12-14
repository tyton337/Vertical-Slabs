package com.tyton.vertical_slabs;

import com.tyton.vertical_slabs.block.VerticalSlabBlock;
import com.tyton.vertical_slabs.client.VerticalSlabUnbakedModel;
import com.tyton.vertical_slabs.util.SlabRegistryManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.client.color.block.BlockColorProvider;
import net.minecraft.client.color.item.ItemColorProvider;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.block.BlockModels;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;

import java.util.HashMap;
import java.util.Map;

@Environment(EnvType.CLIENT)
public class VerticalSlabsClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		ModelLoadingPlugin.register(pluginContext -> {
			Map<Identifier, VerticalSlabUnbakedModel> itemModels = new HashMap<>();

			for (VerticalSlabBlock vertical : SlabRegistryManager.getVerticalSlabs()) {
				BlockState sourceState = doubleSlabState(vertical);
				ModelIdentifier sourceModelId = BlockModels.getModelId(sourceState);
				pluginContext.registerBlockStateResolver(vertical, context -> {
					for (BlockState state : vertical.getStateManager().getStates()) {
						Direction facing = state.get(VerticalSlabBlock.DOUBLE) ? null : state.get(VerticalSlabBlock.FACING);
						context.setModel(state, new VerticalSlabUnbakedModel(sourceModelId, sourceState, facing));
					}
				});
				Identifier id = Registries.BLOCK.getId(vertical);
				itemModels.put(id.withPrefixedPath("item/"),
						new VerticalSlabUnbakedModel(sourceModelId, sourceState, Direction.EAST, true));
			}
			pluginContext.resolveModel().register(context -> itemModels.get(context.id()));
		});

		ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
			for (VerticalSlabBlock vertical : SlabRegistryManager.getVerticalSlabs()) {
				BlockState baseState = vertical.getBase().getDefaultState();
				BlockRenderLayerMap.INSTANCE.putBlock(vertical, RenderLayers.getBlockLayer(baseState));

				BlockColorProvider blockColor = ColorProviderRegistry.BLOCK.get(vertical.getBase());
				if (blockColor != null) {
					ColorProviderRegistry.BLOCK.register(
							(state, world, pos, tintIndex) -> blockColor.getColor(baseState, world, pos, tintIndex),
							vertical);
				}

				ItemColorProvider itemColor = ColorProviderRegistry.ITEM.get(vertical.getBase().asItem());
				if (itemColor != null) {
					ItemStack baseStack = new ItemStack(vertical.getBase());
					ColorProviderRegistry.ITEM.register(
							(stack, tintIndex) -> itemColor.getColor(baseStack, tintIndex),
							vertical);
				}
			}
		});
	}

	private static BlockState doubleSlabState(VerticalSlabBlock vertical) {
		BlockState state = vertical.getBase().getDefaultState();
		if (state.contains(SlabBlock.TYPE)) { state = state.with(SlabBlock.TYPE, SlabType.DOUBLE); }
		if (state.contains(SlabBlock.WATERLOGGED)) { state = state.with(SlabBlock.WATERLOGGED, false); }
		return state;
	}
}
