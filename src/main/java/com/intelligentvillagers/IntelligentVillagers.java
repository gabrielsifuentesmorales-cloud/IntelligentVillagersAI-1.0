
package com.intelligentvillagers;

import com.intelligentvillagers.entity.VillagerAIManager;
import com.intelligentvillagers.network.HireVillagerPayload;
import com.intelligentvillagers.network.OpenHiringScreenPayload;
import com.intelligentvillagers.network.AssignProfessionPayload;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.ResourceLocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IntelligentVillagers implements ModInitializer {

	public static final String MOD_ID = "intelligentvillagers";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		LOGGER.info("======================================");
		LOGGER.info(" Intelligent Villagers AI");
		LOGGER.info(" Inicializando sistemas de IA...");

		PayloadTypeRegistry.playC2S().register(
				HireVillagerPayload.TYPE,
				HireVillagerPayload.CODEC
		);

		PayloadTypeRegistry.playC2S().register(
				AssignProfessionPayload.TYPE,
				AssignProfessionPayload.CODEC
		);

		PayloadTypeRegistry.playS2C().register(
				OpenHiringScreenPayload.TYPE,
				OpenHiringScreenPayload.CODEC
		);

		VillagerAIManager.register();

		LOGGER.info(" Sistema de contratacion registrado");
		LOGGER.info(" Administrador de aldeanos registrado");
		LOGGER.info(" Mod iniciado correctamente");
		LOGGER.info(" Minecraft 1.21.1 - Fabric");
		LOGGER.info("======================================");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}