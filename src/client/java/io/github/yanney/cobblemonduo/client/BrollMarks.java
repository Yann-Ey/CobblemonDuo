package io.github.yanney.cobblemonduo.client;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.function.BiConsumer;

/** Annonce les grands moments de la partie au mod B-roll, qui les marque pour le montage. Sans lui, il ne se passe rien. */
final class BrollMarks {
    private BrollMarks() {}

    static void register() {
        // Les combats ont déjà leur repère ; un badge gagné ne s'annonce que dans le chat, avec la nouvelle limite de niveau.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (key(message).equals("message.cobblemonduo.new_cap")) {
                mark(Component.translatable("broll.cobblemonduo.badge", ((TranslatableContents) message.getContents()).getArgs()), true);
            }
        });
    }

    private static String key(Component text) {
        return text.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    private static void mark(Component name, boolean big) {
        mark(name.getString(), big);
    }

    @SuppressWarnings("unchecked")
    private static void mark(String name, boolean big) {
        if (FabricLoader.getInstance().getObjectShare().get("brollstudio:moment") instanceof BiConsumer<?, ?> moment) {
            ((BiConsumer<String, Boolean>) moment).accept(name, big);
        }
    }
}
