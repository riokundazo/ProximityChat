package com.riokundazo.proximitychat;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.message.MessageType;
import net.minecraft.network.message.SignedMessage;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class Proximitychat implements ModInitializer {

    public static final String MOD_ID = "proximitychat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * カスタムゲームルール: proximitychatrange
     * チャットが届く半径（ブロック単位）。デフォルト 16。
     * OP権限で /gamerule proximitychatrange <値> により変更可能。
     */
    public static GameRules.Key<GameRules.IntRule> PROXIMITY_CHAT_RANGE;

    @Override
    public void onInitialize() {
        // ゲームルール登録
        PROXIMITY_CHAT_RANGE = GameRuleRegistry.register(
                "proximitychatrange",
                GameRules.Category.CHAT,
                GameRuleFactory.createIntRule(16, 1) // デフォルト16、最小値1
        );

        // ALLOW_CHAT_MESSAGE: false を返すとバニラのブロードキャストをキャンセルできる
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(
                (SignedMessage message, ServerPlayerEntity sender, MessageType.Parameters params) -> {
                    // バニラのブロードキャストをキャンセルして自前で配信
                    handleProximityChat(message, sender);
                    return false; // false = バニラのブロードキャストを止める
                }
        );

        LOGGER.info("[ProximityChat] Initialized. Default range: 16 blocks.");
    }

    /**
     * 送信者の周囲 proximitychatrange ブロック以内のプレイヤーにのみチャットを配信する。
     */
    private static void handleProximityChat(SignedMessage message, ServerPlayerEntity sender) {
        ServerWorld world = (ServerWorld) sender.getWorld();

        int range = world.getGameRules().getInt(PROXIMITY_CHAT_RANGE);
        double rangeSquared = (double) range * range;

        // 表示するテキスト: <PlayerName> message
        String rawMessage = message.getSignedContent();
        Text chatText = Text.literal("<" + sender.getName().getString() + "> " + rawMessage);

        Vec3d senderPos = sender.getPos();

        List<ServerPlayerEntity> allPlayers = sender.getServer().getPlayerManager().getPlayerList();
        int count = 0;
        for (ServerPlayerEntity target : allPlayers) {
            if (target.getWorld() != world) continue; // 異なるディメンションはスキップ

            if (target.squaredDistanceTo(senderPos.x, senderPos.y, senderPos.z) <= rangeSquared) {
                target.sendMessage(chatText, false);
                count++;
            }
        }

        LOGGER.info("[ProximityChat] <{}> {} (range={}m, recipients={})",
                sender.getName().getString(), rawMessage, range, count);
    }
}