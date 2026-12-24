package one.ruri.superflight.server.world.skip;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

final class PeerState {
    boolean anchorPending;
    int anchorSeq;
    double ax;
    double ay;
    double az;
    float anchorYaw;
    float anchorPitch;
    int anchorWait;
    boolean resumePending;
    double rx;
    double ry;
    double rz;
    float resumeYaw;
    float resumePitch;
    int resumeWait;
    final ArrayDeque<int[]> chunks = new ArrayDeque<>();
    final ArrayDeque<int[]> surfaces = new ArrayDeque<>();
    final Set<Long> forced = new HashSet<>();
}
