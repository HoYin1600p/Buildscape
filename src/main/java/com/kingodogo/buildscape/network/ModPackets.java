package com.kingodogo.buildscape.network;

import com.kingodogo.buildscape.util.CommonId;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ModPackets {
    public static final int PROTOCOL_VERSION = 6;
    public static final String PROTOCOL_NAME = Integer.toString(PROTOCOL_VERSION);

    private ModPackets() {}

    /** True when a peer reporting {@code remoteVersion} speaks the same packet layout as this build. */
    public static boolean isCompatible(int remoteVersion) {
        return remoteVersion == PROTOCOL_VERSION;
    }

    /** Player-facing text for a version mismatch; {@code peer} is "server" or "client". */
    public static String mismatchMessage(String peer, int remoteVersion) {
        return "BuildScape version mismatch: this " + ("server".equals(peer) ? "client" : "server")
                + " uses network protocol " + PROTOCOL_VERSION + " but the " + peer + " uses " + remoteVersion
                + ". Install the same BuildScape version on both sides.";
    }

    /** Every packet in registration order; the Forge channel is built from the same table. */
    private static final List<Entry<?>> ENTRIES = List.of(
            new Entry<>(SyncBiomeTintPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncBiomeTintPacket::decode, SyncBiomeTintPacket.class),
            new Entry<>(ActionBarMessagePacket.ID, PacketDirection.SERVER_TO_CLIENT, ActionBarMessagePacket::decode, ActionBarMessagePacket.class),
            new Entry<>(SyncConfigPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncConfigPacket::decode, SyncConfigPacket.class),
            new Entry<>(SyncConfigChunkPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncConfigChunkPacket::decode, SyncConfigChunkPacket.class),
            new Entry<>(TreeChopPacket.ID, PacketDirection.CLIENT_TO_SERVER, TreeChopPacket::decode, TreeChopPacket.class),
            new Entry<>(UpdatePillarDataPacket.ID, PacketDirection.CLIENT_TO_SERVER, UpdatePillarDataPacket::decode, UpdatePillarDataPacket.class),
            new Entry<>(SyncPillarIdsPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncPillarIdsPacket::decode, SyncPillarIdsPacket.class),
            new Entry<>(RequestPillarIdsPacket.ID, PacketDirection.CLIENT_TO_SERVER, RequestPillarIdsPacket::decode, RequestPillarIdsPacket.class),
            new Entry<>(UpdateConfigPacket.ID, PacketDirection.CLIENT_TO_SERVER, UpdateConfigPacket::decode, UpdateConfigPacket.class),
            new Entry<>(RemovePillarPacket.ID, PacketDirection.CLIENT_TO_SERVER, RemovePillarPacket::decode, RemovePillarPacket.class),
            new Entry<>(SyncGameRulesPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncGameRulesPacket::decode, SyncGameRulesPacket.class),
            new Entry<>(UpdateGameRulePacket.ID, PacketDirection.CLIENT_TO_SERVER, UpdateGameRulePacket::decode, UpdateGameRulePacket.class),
            new Entry<>(SyncHomemakerCooldownPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncHomemakerCooldownPacket::decode, SyncHomemakerCooldownPacket.class),
            new Entry<>(RotateBlockPacket.ID, PacketDirection.CLIENT_TO_SERVER, RotateBlockPacket::decode, RotateBlockPacket.class),
            new Entry<>(HammerReplacePacket.ID, PacketDirection.CLIENT_TO_SERVER, HammerReplacePacket::decode, HammerReplacePacket.class),
            new Entry<>(BuildersWorkbenchResultsPacket.ID, PacketDirection.CLIENT_TO_SERVER, BuildersWorkbenchResultsPacket::decode, BuildersWorkbenchResultsPacket.class),
            new Entry<>(ClearBiomeBrushPacket.ID, PacketDirection.CLIENT_TO_SERVER, ClearBiomeBrushPacket::decode, ClearBiomeBrushPacket.class),
            new Entry<>(SyncSignFramePacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncSignFramePacket::decode, SyncSignFramePacket.class),
            new Entry<>(ConfettiBurstPacket.ID, PacketDirection.SERVER_TO_CLIENT, ConfettiBurstPacket::decode, ConfettiBurstPacket.class),
            new Entry<>(ResetPillarsPacket.ID, PacketDirection.CLIENT_TO_SERVER, ResetPillarsPacket::decode, ResetPillarsPacket.class),
            new Entry<>(EditRefusedPacket.ID, PacketDirection.SERVER_TO_CLIENT, EditRefusedPacket::decode, EditRefusedPacket.class),
            new Entry<>(SyncPlayerUnlocksPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncPlayerUnlocksPacket::decode, SyncPlayerUnlocksPacket.class),
            new Entry<>(RequestUnlocksRefreshPacket.ID, PacketDirection.CLIENT_TO_SERVER, RequestUnlocksRefreshPacket::decode, RequestUnlocksRefreshPacket.class),
            new Entry<>(ClaimCodeCommandPacket.ID, PacketDirection.SERVER_TO_CLIENT, ClaimCodeCommandPacket::decode, ClaimCodeCommandPacket.class),
            new Entry<>(ReportClientUnlocksPacket.ID, PacketDirection.CLIENT_TO_SERVER, ReportClientUnlocksPacket::decode, ReportClientUnlocksPacket.class),
            new Entry<>(ProtocolHelloPacket.ID, PacketDirection.SERVER_TO_CLIENT, ProtocolHelloPacket::decode, ProtocolHelloPacket.class),
            new Entry<>(ProtocolReplyPacket.ID, PacketDirection.CLIENT_TO_SERVER, ProtocolReplyPacket::decode, ProtocolReplyPacket.class)
    );

    private record Entry<T extends CommonPacket>(CommonId id, PacketDirection direction,
                                                  Function<FriendlyByteBuf, T> decoder, Class<T> type) {}

    public static void registerAll() {
        for (Entry<?> entry : ENTRIES) register(entry);
    }

    private static <T extends CommonPacket> void register(Entry<T> entry) {
        PacketFactory.register(entry.id(), entry.direction(), entry.decoder());
    }

    /** Packet class for every registered id, in registration order (Forge needs the classes up front). */
    public static Map<CommonId, Class<? extends CommonPacket>> packetTypes() {
        Map<CommonId, Class<? extends CommonPacket>> types = new LinkedHashMap<>();
        for (Entry<?> entry : ENTRIES) types.put(entry.id(), entry.type());
        return Collections.unmodifiableMap(types);
    }
}
