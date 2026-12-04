
package com.intelligentvillagers.client;

import com.intelligentvillagers.client.screen.VillagerHiringScreen;
import com.intelligentvillagers.network.OpenHiringScreenPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;

public class IntelligentvillagersClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {

		ClientPlayNetworking.registerGlobalReceiver(
				OpenHiringScreenPayload.TYPE,
				(payload, context) -> {

					context.client().execute(() -> {

						Minecraft minecraft = context.client();

						if (minecraft.level == null) {
							return;
						}

						Entity entity = minecraft.level.getEntity(
								payload.entityId()
						);

						if (entity instanceof Villager villager) {

							minecraft.setScreen(
									new VillagerHiringScreen(
											villager,
											payload.profession(),
											payload.hired()
									)
							);
						}
					});
				}
		);

		System.out.println(
				"Intelligent Villagers AI - Cliente iniciado"
		);
	}
}
