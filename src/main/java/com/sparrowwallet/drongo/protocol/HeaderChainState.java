package com.sparrowwallet.drongo.protocol;

import com.sparrowwallet.drongo.Network;
import com.sparrowwallet.drongo.Utils;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Validates a contiguous chain of Groestlcoin block headers from a trusted anchor, enforcing linkage, the network's required
 * difficulty from block height 100000 (Dark Gravity Wave v3, including the testnet minimum difficulty rule), proof of work,
 * and a median-time-past bound, while accumulating the chain work above the anchor.
 * <p>
 * Groestlcoin Core deliberately does not enforce the difficulty target below height 100000 because the original Dark Gravity
 * Wave calculation is non-deterministic in its floating point arithmetic. Below that height only linkage, proof of work against
 * the claimed target (bounded by the network proof-of-work limit) and median-time-past are checked.
 * <p>
 * The median-time-past bound is only enforced once eleven headers are available, because the eleven headers below the anchor are not
 * available to seed it. The first ten headers above a shallow anchor are therefore accepted with any timestamp.
 */
public class HeaderChainState {
    //Kept for API compatibility. Groestlcoin retargets every block with DGW/DGW3, not every 2016 blocks.
    public static final int RETARGET_INTERVAL = 2016;
    public static final int TARGET_TIMESPAN_SECS = 14 * 24 * 60 * 60;
    public static final int TARGET_SPACING_SECS = 60;
    public static final int DGW3_START_HEIGHT = 100000;
    private static final int MEDIAN_TIME_SPAN = 11;
    private static final int DGW3_WINDOW = 24;
    private static final int DGW_WINDOW = 120;
    private static final BigInteger TWO_256 = BigInteger.ONE.shiftLeft(256);
    private static final BigInteger MAX_256 = TWO_256.subtract(BigInteger.ONE);

    private final int anchorHeight;
    private int height;
    private Sha256Hash hash;
    private BigInteger chainWork;
    private final Deque<HistoryEntry> history = new ArrayDeque<>(DGW_WINDOW);
    private final Deque<Long> recentTimes = new ArrayDeque<>(MEDIAN_TIME_SPAN);

    /**
     * Anchors the chain at the last header of the supplied lookback list. The list must end at anchorHeight and contain enough
     * preceding headers for the applicable DGW window (120 before height 100000, 24 from height 100000).
     */
    public HeaderChainState(int anchorHeight, Sha256Hash anchorHash, List<BlockHeader> lookback) {
        if(anchorHeight < 0) {
            throw new IllegalArgumentException("Anchor height cannot be negative");
        }
        if(lookback == null || lookback.isEmpty()) {
            throw new IllegalArgumentException("A Groestlcoin header chain anchor requires its lookback headers");
        }

        int firstHeight = anchorHeight - lookback.size() + 1;
        if(firstHeight < 0) {
            throw new IllegalArgumentException("Lookback of " + lookback.size() + " headers does not fit below anchor height " + anchorHeight);
        }
        int requiredLookback = anchorHeight >= DGW3_START_HEIGHT - 1 - DGW3_WINDOW ? DGW3_WINDOW : 1;
        if(lookback.size() < requiredLookback) {
            throw new IllegalArgumentException("Lookback of " + lookback.size() + " headers is too short for anchor height " + anchorHeight + ", need " + requiredLookback);
        }

        BlockHeader previous = null;
        for(int i = 0; i < lookback.size(); i++) {
            BlockHeader header = lookback.get(i);
            if(previous != null && !header.getPrevBlockHash().equals(previous.getHash())) {
                throw new IllegalArgumentException("Lookback headers are not linked at height " + (firstHeight + i));
            }
            if(i == lookback.size() - 1 && !header.getHash().equals(anchorHash)) {
                throw new IllegalArgumentException("Lookback does not end at the anchor hash");
            }
            history.addLast(new HistoryEntry(firstHeight + i, header.getTime(), header.getDifficultyTarget()));
            previous = header;
        }

        List<HistoryEntry> tail = new ArrayList<>(history);
        for(int i = Math.max(0, tail.size() - MEDIAN_TIME_SPAN); i < tail.size(); i++) {
            recentTimes.addLast(tail.get(i).time);
        }

        this.anchorHeight = anchorHeight;
        this.height = anchorHeight;
        this.hash = anchorHash;
        this.chainWork = BigInteger.ZERO;
    }

    public synchronized void add(BlockHeader header) throws VerificationException {
        if(!header.getPrevBlockHash().equals(hash)) {
            throw new VerificationException("Header at height " + (height + 1) + " does not link to the previous header");
        }

        long requiredBits = getRequiredDifficulty(header);
        if(header.getDifficultyTarget() != requiredBits) {
            throw new VerificationException("Header at height " + (height + 1) + " has difficulty target " + Long.toHexString(header.getDifficultyTarget())
                    + " but the chain requires " + Long.toHexString(requiredBits));
        }
        if(!header.verifyProofOfWork()) {
            throw new VerificationException("Header at height " + (height + 1) + " does not meet its required proof of work target");
        }
        if(recentTimes.size() == MEDIAN_TIME_SPAN && header.getTime() <= getMedianTimePast()) {
            throw new VerificationException("Header at height " + (height + 1) + " is timestamped at or before the median of the last " + MEDIAN_TIME_SPAN + " headers");
        }

        height++;
        hash = header.getHash();
        chainWork = chainWork.add(getWork(header.getDifficultyTarget()));
        history.addLast(new HistoryEntry(height, header.getTime(), header.getDifficultyTarget()));
        while(history.size() > DGW_WINDOW) {
            history.removeFirst();
        }
        if(recentTimes.size() == MEDIAN_TIME_SPAN) {
            recentTimes.removeFirst();
        }
        recentTimes.addLast(header.getTime());
    }

    private long getRequiredDifficulty(BlockHeader header) {
        //Groestlcoin Core only enforces GetNextWorkRequired once the previous block height is at least 99999.
        if(height < DGW3_START_HEIGHT - 1) {
            return header.getDifficultyTarget();
        }

        Network network = Network.get();
        if(allowsMinDifficultyBlocks(network)) {
            HistoryEntry last = history.peekLast();
            long powLimitBits = Utils.encodeCompactBits(network.getProofOfWorkLimit());
            if(last != null && header.getTime() > last.time + 2L * TARGET_SPACING_SECS) {
                return powLimitBits;
            }
        }

        return calculateDarkGravityWave3();
    }

    /** Testnet3, testnet4 and regtest allow a minimum-difficulty block after two target-spacing intervals. */
    public static boolean allowsMinDifficultyBlocks(Network network) {
        return network == Network.TESTNET || network == Network.TESTNET4 || network == Network.REGTEST;
    }

    /** Groestlcoin Core DarkGravityWave v3, used from block height 100000. */
    private long calculateDarkGravityWave3() {
        long powLimitBits = Utils.encodeCompactBits(Network.get().getProofOfWorkLimit());
        if(height < DGW3_WINDOW) {
            return powLimitBits;
        }

        List<HistoryEntry> entries = new ArrayList<>(history);
        if(entries.size() < DGW3_WINDOW) {
            throw new IllegalStateException("Missing lookback headers for DGW3 at height " + height);
        }

        long actualTimespan = 0;
        long lastBlockTime = 0;
        long countBlocks = 0;
        BigInteger pastDifficultyAverage = BigInteger.ZERO;
        BigInteger pastDifficultyAveragePrev = BigInteger.ZERO;

        for(int index = entries.size() - 1; index >= 0 && countBlocks < DGW3_WINDOW; index--) {
            HistoryEntry entry = entries.get(index);
            if(entry.height <= 0) {
                break;
            }
            countBlocks++;
            BigInteger target = Utils.decodeCompactBits(entry.bits);
            if(countBlocks == 1) {
                pastDifficultyAverage = target;
            } else {
                pastDifficultyAverage = pastDifficultyAveragePrev.multiply(BigInteger.valueOf(countBlocks))
                        .add(target).divide(BigInteger.valueOf(countBlocks + 1)).and(MAX_256);
            }
            pastDifficultyAveragePrev = pastDifficultyAverage;

            if(lastBlockTime > 0) {
                actualTimespan += lastBlockTime - entry.time;
            }
            lastBlockTime = entry.time;
        }

        BigInteger newTarget = pastDifficultyAverage;
        long targetTimespan = countBlocks * TARGET_SPACING_SECS;
        if(actualTimespan < targetTimespan / 3) {
            actualTimespan = targetTimespan / 3;
        }
        if(actualTimespan > targetTimespan * 3) {
            actualTimespan = targetTimespan * 3;
        }
        newTarget = newTarget.multiply(BigInteger.valueOf(actualTimespan)).divide(BigInteger.valueOf(targetTimespan)).and(MAX_256);

        BigInteger powLimit = Network.get().getProofOfWorkLimit();
        if(newTarget.compareTo(powLimit) > 0) {
            newTarget = powLimit;
        }
        return Utils.encodeCompactBits(newTarget);
    }

    /** The expected work to produce a block at this compact target, following Groestlcoin Core's GetBlockProof: 2^256 / (target + 1). */
    public static BigInteger getWork(long compactBits) {
        return TWO_256.divide(Utils.decodeCompactBits(compactBits).add(BigInteger.ONE));
    }

    public synchronized int getAnchorHeight() {
        return anchorHeight;
    }

    public synchronized int getHeight() {
        return height;
    }

    public synchronized Sha256Hash getHash() {
        return hash;
    }

    /** The work accumulated by the headers added above the anchor, which is comparable across candidate chains only when they share it. */
    public synchronized BigInteger getChainWork() {
        return chainWork;
    }

    private long getMedianTimePast() {
        List<Long> times = new ArrayList<>(recentTimes);
        times.sort(null);
        return times.get(times.size() / 2);
    }

    private record HistoryEntry(int height, long time, long bits) {
    }
}
