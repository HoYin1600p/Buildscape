package com.kingodogo.buildscape.network;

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

    public static void registerAll() {
        PacketFactory.register(SyncBiomeTintPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncBiomeTintPacket::decode);
        PacketFactory.register(ActionBarMessagePacket.ID, PacketDirection.SERVER_TO_CLIENT, ActionBarMessagePacket::decode);
        PacketFactory.register(SyncConfigPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncConfigPacket::decode);
        PacketFactory.register(SyncConfigChunkPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncConfigChunkPacket::decode);
        PacketFactory.register(TreeChopPacket.ID, PacketDirection.CLIENT_TO_SERVER, TreeChopPacket::decode);
        PacketFactory.register(UpdatePillarDataPacket.ID, PacketDirection.CLIENT_TO_SERVER, UpdatePillarDataPacket::decode);
        PacketFactory.register(SyncPillarIdsPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncPillarIdsPacket::decode);
        PacketFactory.register(RequestPillarIdsPacket.ID, PacketDirection.CLIENT_TO_SERVER, RequestPillarIdsPacket::decode);
        PacketFactory.register(UpdateConfigPacket.ID, PacketDirection.CLIENT_TO_SERVER, UpdateConfigPacket::decode);
        PacketFactory.register(RemovePillarPacket.ID, PacketDirection.CLIENT_TO_SERVER, RemovePillarPacket::decode);
        PacketFactory.register(SyncGameRulesPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncGameRulesPacket::decode);
        PacketFactory.register(UpdateGameRulePacket.ID, PacketDirection.CLIENT_TO_SERVER, UpdateGameRulePacket::decode);
        PacketFactory.register(SyncHomemakerCooldownPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncHomemakerCooldownPacket::decode);
        PacketFactory.register(RotateBlockPacket.ID, PacketDirection.CLIENT_TO_SERVER, RotateBlockPacket::decode);
        PacketFactory.register(HammerReplacePacket.ID, PacketDirection.CLIENT_TO_SERVER, HammerReplacePacket::decode);
        PacketFactory.register(BuildersWorkbenchResultsPacket.ID, PacketDirection.CLIENT_TO_SERVER, BuildersWorkbenchResultsPacket::decode);
        PacketFactory.register(ClearBiomeBrushPacket.ID, PacketDirection.CLIENT_TO_SERVER, ClearBiomeBrushPacket::decode);
        PacketFactory.register(SyncSignFramePacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncSignFramePacket::decode);
        PacketFactory.register(ConfettiBurstPacket.ID, PacketDirection.SERVER_TO_CLIENT, ConfettiBurstPacket::decode);
        PacketFactory.register(ResetPillarsPacket.ID, PacketDirection.CLIENT_TO_SERVER, ResetPillarsPacket::decode);
        PacketFactory.register(EditRefusedPacket.ID, PacketDirection.SERVER_TO_CLIENT, EditRefusedPacket::decode);
        PacketFactory.register(SyncPlayerUnlocksPacket.ID, PacketDirection.SERVER_TO_CLIENT, SyncPlayerUnlocksPacket::decode);
        PacketFactory.register(RequestUnlocksRefreshPacket.ID, PacketDirection.CLIENT_TO_SERVER, RequestUnlocksRefreshPacket::decode);
        PacketFactory.register(ClaimCodeCommandPacket.ID, PacketDirection.SERVER_TO_CLIENT, ClaimCodeCommandPacket::decode);
        PacketFactory.register(ReportClientUnlocksPacket.ID, PacketDirection.CLIENT_TO_SERVER, ReportClientUnlocksPacket::decode);
        PacketFactory.register(ProtocolHelloPacket.ID, PacketDirection.SERVER_TO_CLIENT, ProtocolHelloPacket::decode);
        PacketFactory.register(ProtocolReplyPacket.ID, PacketDirection.CLIENT_TO_SERVER, ProtocolReplyPacket::decode);
    }
}
