package com.tyton.vertical_slabs.block;

import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;


public class VerticalSlabItem extends BlockItem {
  public VerticalSlabItem(VerticalSlabBlock block, Settings settings) {
    super(block, settings);
  }

  @Override
  public Text getName() {
    return getBlock().getName();
  }

  @Override
  public Text getName(ItemStack stack) {
    return getBlock().getName();
  }
}
