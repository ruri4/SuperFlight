package one.ruri.superflight.client.world.bridge;

import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.network.PeerPackets;
import org.slf4j.Logger;

final class PeerRequests {
    private static final Logger LOG = ModLog.forClass(PeerRequests.class);

    static final int OP_HELLO = 0;
    static final int OP_ANCHOR = 1;
    static final int OP_PUSH_CHUNK = 2;
    static final int OP_REQUEST_CHUNK = 3;
    static final int OP_CHUNK_STATUS = 6;
    static final int OP_ROTATION = 9;
    static final int OP_CLEAR_GLIDE = 10;
    static final int OP_STATUS = 12;
    static final int OP_BODY_GUARD = 13;
    static final int OP_RESUME = 14;
    static final int OP_SURFACE_RESCUE = 15;
    static final int OP_CANCEL_ANCHOR = 16;

    private static int nextSeq = 1;

    private PeerRequests() {}

    static void reset() {
        nextSeq = 1;
    }

    static void send(int op, int a, int b) {
        send(op, 0.0, 0.0, 0.0, 0.0F, 0.0F, a, b);
    }

    static int send(int op, double x, double y, double z, float yaw, float pitch, int a, int b) {
        int seq = nextSeq++;
        try {
            ClientNetwork.sendToServer(new PeerPackets.C2SPeerRequest(seq, op, x, y, z, yaw, pitch, a, b));
            return seq;
        } catch (RuntimeException error) {
            LOG.debug("peer request send failed: {}", error.toString());
            return -1;
        }
    }
}
