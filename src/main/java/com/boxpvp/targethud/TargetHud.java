package com.boxpvp.targethud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class TargetHud implements ClientModInitializer {
    // Ajustes
    private static final long DURACAO_MS = 4000;   // tempo na tela apos o ultimo golpe
    private static final int DESLOC_X = 20;        // distancia da mira para a direita
    private static final int DESLOC_Y = 20;        // distancia da mira para baixo
    private static final int LARGURA = 132, ALTURA = 50;

    private AbstractClientPlayer alvo;
    private long ultimoGolpe;
    private float barra = 1f;

    @Override
    public void onInitializeClient() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof AbstractClientPlayer p) {
                if (p != alvo) barra = fracaoVida(p);
                alvo = p;
                ultimoGolpe = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("targethud", "alvo"), this::desenhar);
    }

    private static float fracaoVida(AbstractClientPlayer p) {
        return Math.max(0f, Math.min(1f, p.getHealth() / p.getMaxHealth()));
    }

    private void desenhar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (alvo == null || mc.player == null || mc.options.hideGui) return;
        if (System.currentTimeMillis() - ultimoGolpe > DURACAO_MS
                || alvo.isRemoved() || !alvo.isAlive() || alvo.level() != mc.level) {
            alvo = null;
            return;
        }
        // Nada de informacao atraves de parede ou de jogador invisivel
        if (alvo.isInvisible() || !mc.player.hasLineOfSight(alvo)) return;

        int x = g.guiWidth() / 2 + DESLOC_X;
        int y = g.guiHeight() / 2 + DESLOC_Y;

        // Fundo com cantos arredondados
        g.fill(x + 2, y, x + LARGURA - 2, y + ALTURA, 0xA0101014);
        g.fill(x, y + 2, x + 2, y + ALTURA - 2, 0xA0101014);
        g.fill(x + LARGURA - 2, y + 2, x + LARGURA, y + ALTURA - 2, 0xA0101014);

        PlayerFaceRenderer.draw(g, alvo.getSkin(), x + 5, y + 5, 24);

        int tx = x + 34;
        g.drawString(mc.font, alvo.getName().getString(), tx, y + 5, 0xFFFFFFFF, true);

        float vida = alvo.getHealth() + alvo.getAbsorptionAmount();
        g.drawString(mc.font, String.format("%.1f \u2764", vida), tx, y + 16, 0xFFBBBBBB, false);

        // Barra de vida suave
        float alvoBarra = fracaoVida(alvo);
        barra += (alvoBarra - barra) * Math.min(1f, delta.getRealtimeDeltaTicks() * 0.4f);
        int larguraBarra = LARGURA - 39;
        int cor = 0xFF000000 | ((int) (255 * (1 - barra)) << 16) | ((int) (220 * barra) << 8) | 0x40;
        g.fill(tx, y + 26, tx + larguraBarra, y + 29, 0xFF333338);
        g.fill(tx, y + 26, tx + Math.round(larguraBarra * barra), y + 29, cor);

        // Armadura e item na mao
        ItemStack[] itens = {
            alvo.getItemBySlot(EquipmentSlot.HEAD),
            alvo.getItemBySlot(EquipmentSlot.CHEST),
            alvo.getItemBySlot(EquipmentSlot.LEGS),
            alvo.getItemBySlot(EquipmentSlot.FEET),
            alvo.getMainHandItem()
        };
        int ix = x + 34;
        for (ItemStack item : itens) {
            if (!item.isEmpty()) {
                g.renderItem(item, ix, y + 31);
                g.renderItemDecorations(mc.font, item, ix, y + 31);
            }
            ix += 18;
        }
    }
}
