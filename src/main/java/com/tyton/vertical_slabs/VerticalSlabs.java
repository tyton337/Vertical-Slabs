package com.tyton.vertical_slabs;

import com.tyton.vertical_slabs.util.SlabRegistryManager;
import net.fabricmc.api.ModInitializer;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class VerticalSlabs implements ModInitializer {
	public static final String MOD_ID = "vertical_slabs";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		SlabRegistryManager.init();
	}


}