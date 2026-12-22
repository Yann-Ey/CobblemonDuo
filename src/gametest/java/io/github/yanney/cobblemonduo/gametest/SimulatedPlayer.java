package io.github.yanney.cobblemonduo.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Un vrai joueur côté serveur, sans jeu derrière : ses paquets partent dans un canal vide. */
final class SimulatedPlayer {
    private SimulatedPlayer() {}

    static ServerPlayer join(GameTestHelper helper, BlockPos relative) {
        MinecraftServer server = helper.getLevel().getServer();
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Joueur");
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), profile, ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(relative));
        player.teleportTo(helper.getLevel(), at.x, at.y, at.z, 0F, 0F);
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        return player;
    }

    static void leave(ServerPlayer player) {
        player.getServer().getPlayerList().remove(player);
    }
}
