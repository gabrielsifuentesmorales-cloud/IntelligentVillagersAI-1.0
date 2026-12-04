
package com.intelligentvillagers.client.screen;

import com.intelligentvillagers.network.AssignProfessionPayload;
import com.intelligentvillagers.network.HireVillagerPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.Villager;

import java.util.UUID;

public class VillagerHiringScreen extends Screen {

    private final UUID villagerId;
    private final String profession;
    private final boolean hired;

    public VillagerHiringScreen(
            Villager villager,
            String profession,
            boolean hired
    ) {
        super(Component.literal("Intelligent Villagers AI"));

        this.villagerId = villager.getUUID();
        this.profession = profession;
        this.hired = hired;
    }

    @Override
    protected void init() {

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        int buttonWidth = 200;
        int buttonHeight = 20;
        int startY = centerY - 20;

        // SELECCION DE PROFESIONES

        if (!hired) {

            this.addRenderableWidget(
                    Button.builder(
                            Component.literal("Asignar: Minero"),
                            button -> assignProfession("MINER")
                    ).bounds(
                            centerX - buttonWidth / 2,
                            startY,
                            buttonWidth,
                            buttonHeight
                    ).build()
            );

            this.addRenderableWidget(
                    Button.builder(
                            Component.literal("Asignar: Agricultor"),
                            button -> assignProfession("FARMER")
                    ).bounds(
                            centerX - buttonWidth / 2,
                            startY + 25,
                            buttonWidth,
                            buttonHeight
                    ).build()
            );

            this.addRenderableWidget(
                    Button.builder(
                            Component.literal("Asignar: Almacenamiento"),
                            button -> assignProfession("STORAGE_MANAGER")
                    ).bounds(
                            centerX - buttonWidth / 2,
                            startY + 50,
                            buttonWidth,
                            buttonHeight
                    ).build()
            );
        }

        // CONTRATACION

        if ("MINER".equals(profession) && !hired) {

            this.addRenderableWidget(
                    Button.builder(
                            Component.literal("Contratar - 10 esmeraldas"),
                            button -> {

                                ClientPlayNetworking.send(
                                        new HireVillagerPayload(villagerId)
                                );

                                this.onClose();
                            }
                    ).bounds(
                            centerX - buttonWidth / 2,
                            startY + 80,
                            buttonWidth,
                            buttonHeight
                    ).build()
            );
        }

        // CERRAR

        this.addRenderableWidget(
                Button.builder(
                        Component.literal("Cerrar"),
                        button -> this.onClose()
                ).bounds(
                        centerX - buttonWidth / 2,
                        centerY + 90,
                        buttonWidth,
                        buttonHeight
                ).build()
        );
    }

    private void assignProfession(String profession) {

        ClientPlayNetworking.send(
                new AssignProfessionPayload(
                        villagerId,
                        profession
                )
        );

        this.onClose();
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        this.renderBackground(
                graphics,
                mouseX,
                mouseY,
                partialTick
        );

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        graphics.drawCenteredString(
                this.font,
                this.title,
                centerX,
                centerY - 85,
                0xFFFFFF
        );

        graphics.drawCenteredString(
                this.font,
                "Profesion actual: " + profession,
                centerX,
                centerY - 65,
                0xAAAAAA
        );

        if (hired) {

            graphics.drawCenteredString(
                    this.font,
                    "Este aldeano ya esta contratado.",
                    centerX,
                    centerY - 45,
                    0xFF5555
            );

        } else {

            graphics.drawCenteredString(
                    this.font,
                    "Selecciona una profesion:",
                    centerX,
                    centerY - 45,
                    0x55FF55
            );

            if ("MINER".equals(profession)) {

                graphics.drawCenteredString(
                        this.font,
                        "Contratacion: 10 esmeraldas",
                        centerX,
                        centerY + 65,
                        0x55FF55
                );
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
