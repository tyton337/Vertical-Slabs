package com.tyton.vertical_slabs.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tyton.vertical_slabs.VerticalSlabs;
import com.tyton.vertical_slabs.block.VerticalSlabBlock;
import com.tyton.vertical_slabs.block.VerticalSlabItem;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SlabBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import pers.solid.brrp.v1.api.RuntimeResourcePack;
import pers.solid.brrp.v1.fabric.api.RRPCallback;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class SlabRegistryManager {
  public static final RuntimeResourcePack RUNTIME_PACK = RuntimeResourcePack.create(
      new Identifier(VerticalSlabs.MOD_ID, "runtime_pack")
  );

  private static final List<VerticalSlabBlock> VERTICAL_SLABS = Collections.synchronizedList(new ArrayList<>());
  private static boolean dataGenerated = false;

  public static List<VerticalSlabBlock> getVerticalSlabs() {
    synchronized (VERTICAL_SLABS) {
      return List.copyOf(VERTICAL_SLABS);
    }
  }

  public static void init() {
    RegistryEntryAddedCallback.event(Registries.BLOCK).register((rawId, id, block) -> processSlab(id, block));

    for (Identifier id : new ArrayList<>(Registries.BLOCK.getIds())) {
      processSlab(id, Registries.BLOCK.get(id));
    }

    RRPCallback.BEFORE_VANILLA.register(packs -> {
      generateData();
      packs.add(RUNTIME_PACK);
    });

    ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(entries -> {
      for (VerticalSlabBlock block : getVerticalSlabs()) {
        entries.add(block);
      }
    });
  }

  private static void processSlab(Identifier originId, Block block) {
    if (!(block instanceof SlabBlock)) { return; }
    if (originId.getNamespace().equals(VerticalSlabs.MOD_ID)) { return; }

    Identifier targetId = verticalIdFor(originId);
    if (Registries.BLOCK.containsId(targetId)) { return; }

    int luminance = block.getDefaultState().getLuminance();
    AbstractBlock.Settings settings = AbstractBlock.Settings.copy(block)
        .luminance(state -> luminance)
        .mapColor(block.getDefaultMapColor());

    VerticalSlabBlock verticalSlab = Registry.register(Registries.BLOCK, targetId, new VerticalSlabBlock(block, settings));
    Registry.register(Registries.ITEM, targetId, new VerticalSlabItem(verticalSlab, new Item.Settings()));
    VERTICAL_SLABS.add(verticalSlab);
  }

  public static Identifier verticalIdFor(Identifier originId) {
    String path = originId.getNamespace().equals("minecraft")
        ? originId.getPath()
        : originId.getNamespace() + "_" + originId.getPath();
    return new Identifier(VerticalSlabs.MOD_ID, "vertical_" + path.replace('/', '_'));
  }

  private static synchronized void generateData() {
    if (dataGenerated) { return; }
    dataGenerated = true;

    for (VerticalSlabBlock vertical : getVerticalSlabs()) {
      Identifier verticalId = Registries.BLOCK.getId(vertical);

      RUNTIME_PACK.addData(
          new Identifier(VerticalSlabs.MOD_ID, "loot_tables/blocks/" + verticalId.getPath() + ".json"),
          bytes(createLootTable(verticalId))
      );

      Item baseItem = vertical.getBase().asItem();
      if (baseItem == Items.AIR) { continue; }
      Identifier baseItemId = Registries.ITEM.getId(baseItem);

      RUNTIME_PACK.addData(
          new Identifier(VerticalSlabs.MOD_ID, "recipes/" + verticalId.getPath() + ".json"),
          bytes(createShapelessRecipe(baseItemId.toString(), verticalId.toString()))
      );
      RUNTIME_PACK.addData(
          new Identifier(VerticalSlabs.MOD_ID, "recipes/" + verticalId.getPath() + "_revert.json"),
          bytes(createShapelessRecipe(verticalId.toString(), baseItemId.toString()))
      );
    }
    VerticalSlabs.LOGGER.info("Generated data for {} vertical slabs", VERTICAL_SLABS.size());
  }

  private static byte[] bytes(JsonObject json) {
    return json.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static JsonObject createLootTable(Identifier blockId) {
    JsonObject properties = new JsonObject();
    properties.addProperty("double", "true");
    JsonObject stateCondition = new JsonObject();
    stateCondition.addProperty("condition", "minecraft:block_state_property");
    stateCondition.addProperty("block", blockId.toString());
    stateCondition.add("properties", properties);
    JsonArray setCountConditions = new JsonArray();
    setCountConditions.add(stateCondition);

    JsonObject setCount = new JsonObject();
    setCount.addProperty("function", "minecraft:set_count");
    setCount.addProperty("count", 2);
    setCount.addProperty("add", false);
    setCount.add("conditions", setCountConditions);

    JsonObject explosionDecay = new JsonObject();
    explosionDecay.addProperty("function", "minecraft:explosion_decay");

    JsonArray functions = new JsonArray();
    functions.add(setCount);
    functions.add(explosionDecay);

    JsonObject entry = new JsonObject();
    entry.addProperty("type", "minecraft:item");
    entry.addProperty("name", blockId.toString());
    entry.add("functions", functions);
    JsonArray entries = new JsonArray();
    entries.add(entry);

    JsonObject pool = new JsonObject();
    pool.addProperty("rolls", 1);
    pool.addProperty("bonus_rolls", 0);
    pool.add("entries", entries);
    JsonArray pools = new JsonArray();
    pools.add(pool);

    JsonObject table = new JsonObject();
    table.addProperty("type", "minecraft:block");
    table.add("pools", pools);
    return table;
  }

  private static JsonObject createShapelessRecipe(String inputItem, String outputItem) {
    JsonObject recipe = new JsonObject();
    recipe.addProperty("type", "minecraft:crafting_shapeless");

    JsonArray ingredients = new JsonArray();
    JsonObject ingredient = new JsonObject();
    ingredient.addProperty("item", inputItem);
    ingredients.add(ingredient);
    recipe.add("ingredients", ingredients);

    JsonObject result = new JsonObject();
    result.addProperty("item", outputItem);
    result.addProperty("count", 1);
    recipe.add("result", result);

    return recipe;
  }
}
