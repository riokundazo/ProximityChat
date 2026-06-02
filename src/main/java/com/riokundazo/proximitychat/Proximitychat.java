package com.riokundazo.proximitychat;

import net.fabricmc.api.ModInitializer;
import net.minecraft.world.rule.GameRuleCategory;
import net.minecraft.world.rule.GameRuleType;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.message.MessageType;
import net.minecraft.network.message.SignedMessage;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.rule.GameRule;
import net.minecraft.world.rule.GameRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.world.rule.GameRuleCategory;

import java.util.List;

public class Proximitychat implements ModInitializer {

    public static final String MOD_ID = "proximitychat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * カスタムゲームルール: proximitychatrange
     * チャットが届く半径（ブロック単位）。デフォルト 16。
     * OP権限で /gamerule proximitychatrange <値> により変更可能。
     */
    public static final GameRule<Integer> PROXIMITY_CHAT_RANGE = GameRuleBuilder.forInteger(16)
            .category(GameRuleCategory.CHAT)
            .buildAndRegister(Identifier.of("minecraft", "proximitychatrange"));

    @Override
    public void onInitialize() {
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(
                (SignedMessage message, ServerPlayerEntity sender, MessageType.Parameters params) -> {
                    handleProximityChat(message, sender);
                    return false;
                }
        );

        LOGGER.info("[ProximityChat] Initialized.");
    }

    /**
     * 送信者の周囲 proximitychatrange ブロック以内のプレイヤーにのみチャットを配信する。
     */
    private static void handleProximityChat(SignedMessage message, ServerPlayerEntity sender) {
        ServerWorld world = (ServerWorld) sender.getEntityWorld();

        int range = world.getGameRules().getValue(PROXIMITY_CHAT_RANGE);
        double rangeSquared = (double) range * range;

        // 表示するテキスト: <PlayerName> message
        String rawMessage = message.getSignedContent();
        Text chatText = Text.literal("<" + sender.getName().getString() + "> " + rawMessage);

        Vec3d senderPos = sender.getEntityPos();

        List<ServerPlayerEntity> allPlayers = world.getServer().getPlayerManager().getPlayerList();
        int count = 0;
        for (ServerPlayerEntity target : allPlayers) {
            if (target.getEntityWorld() != world) continue; // 異なるディメンションはスキップ

            if (target.squaredDistanceTo(senderPos.x, senderPos.y, senderPos.z) <= rangeSquared) {
                target.sendMessage(chatText, false);
                count++;
            }
        }

        LOGGER.info("[ProximityChat] <{}> {} (range={}m, recipients={})",
                sender.getName().getString(), rawMessage, range, count);
    }
}