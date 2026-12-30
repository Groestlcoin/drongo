package com.sparrowwallet.drongo.protocol;

import com.sparrowwallet.drongo.Network;
import com.sparrowwallet.drongo.Utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The per-network Groestlcoin header checkpoints compiled into the binary: trusted header hashes every 2016 blocks for historical
 * header linkage, together with the lookback headers ending at the last checkpoint. Groestlcoin retargets every block from height
 * 100000 using Dark Gravity Wave v3, so the 24 lookback headers ending at the final checkpoint are needed to validate the header
 * immediately after the final checkpoint and every header after it.
 */
public class HeaderCheckpoints {
    private static final String CHECKPOINTS_RESOURCE_DIR = "/checkpoints/";
    private static final Map<Network, HeaderCheckpoints> NETWORK_CHECKPOINTS = new EnumMap<>(Network.class);
    private static final int LOOKBACK_DGW3 = 24;
    private static final int LOOKBACK_DGW = 120;

    private final Network network;
    private final Map<Integer, Sha256Hash> hashes;
    private final Map<Integer, Long> bits;
    private final List<BlockHeader> lookbackHeaders;
    private final int maxHeight;

    private HeaderCheckpoints(Network network, Map<Integer, Sha256Hash> hashes, Map<Integer, Long> bits, List<BlockHeader> lookbackHeaders) {
        if(hashes.isEmpty()) {
            throw new IllegalStateException("No checkpoints found for " + network);
        }

        this.network = network;
        this.maxHeight = Collections.max(hashes.keySet());
        if(!lookbackHeaders.isEmpty()) {
            BlockHeader last = lookbackHeaders.get(lookbackHeaders.size() - 1);
            if(!last.getHash().equals(hashes.get(maxHeight))) {
                throw new IllegalStateException("Lookback for " + network + " does not end at its last checkpoint hash");
            }
        }
        this.hashes = Collections.unmodifiableMap(new LinkedHashMap<>(hashes));
        this.bits = Collections.unmodifiableMap(new LinkedHashMap<>(bits));
        this.lookbackHeaders = List.copyOf(lookbackHeaders);
    }

    /** The checkpoints for the given network, parsed from its resource on first use and cached. Regtest anchors at genesis. */
    public static synchronized HeaderCheckpoints get(Network network) {
        return NETWORK_CHECKPOINTS.computeIfAbsent(network, HeaderCheckpoints::load);
    }

    private static HeaderCheckpoints load(Network network) {
        if(network == Network.REGTEST) {
            BlockHeader genesis = network.getGenesisHeader();
            Map<Integer, Sha256Hash> hashes = new LinkedHashMap<>();
            Map<Integer, Long> bits = new LinkedHashMap<>();
            hashes.put(0, genesis.getHash());
            bits.put(0, genesis.getDifficultyTarget());
            return new HeaderCheckpoints(network, hashes, bits, List.of(genesis));
        }

        String resource = CHECKPOINTS_RESOURCE_DIR + network.getName() + ".txt";
        try(InputStream inputStream = HeaderCheckpoints.class.getResourceAsStream(resource)) {
            if(inputStream == null) {
                throw new IllegalStateException("No checkpoints resource at " + resource);
            }

            return parse(network, inputStream);
        } catch(IOException e) {
            throw new UncheckedIOException("Failed to read " + resource, e);
        }
    }

    static HeaderCheckpoints parse(Network network, InputStream inputStream) throws IOException {
        TreeMap<Integer, Sha256Hash> hashes = new TreeMap<>();
        Map<Integer, Long> bits = new LinkedHashMap<>();
        List<BlockHeader> lookback = new ArrayList<>();
        int previousLookbackHeight = -1;
        int lastLookbackHeight = -1;

        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        String line;
        int lineNumber = 0;
        while((line = reader.readLine()) != null) {
            lineNumber++;
            if(line.isBlank() || line.startsWith("#")) {
                continue;
            }

            String[] parts = line.trim().split("\\s+");
            if(parts[0].equals("pin")) {
                if(parts.length != 4 || parts[2].length() != 64 || parts[3].length() != 8) {
                    throw malformed(network, lineNumber, line, null);
                }
                try {
                    int height = Integer.parseInt(parts[1]);
                    Sha256Hash hash = Sha256Hash.wrap(parts[2]);
                    long compactBits = Long.parseLong(parts[3], 16);
                    if(hashes.put(height, hash) != null) {
                        throw new IllegalStateException("Duplicate checkpoint height " + height + " for " + network);
                    }
                    bits.put(height, compactBits);
                } catch(IllegalArgumentException | ProtocolException e) {
                    throw malformed(network, lineNumber, line, e);
                }
            } else if(parts[0].equals("header")) {
                if(parts.length != 3 || parts[1].length() == 0 || parts[2].length() != 160) {
                    throw malformed(network, lineNumber, line, null);
                }
                try {
                    int height = Integer.parseInt(parts[1]);
                    if(previousLookbackHeight >= 0 && height != previousLookbackHeight + 1) {
                        throw new IllegalStateException("Non-contiguous lookback headers for " + network + " at line " + lineNumber);
                    }
                    previousLookbackHeight = height;
                    lastLookbackHeight = height;
                    lookback.add(new BlockHeader(Utils.hexToBytes(parts[2])));
                } catch(IllegalArgumentException | ProtocolException e) {
                    throw malformed(network, lineNumber, line, e);
                }
            } else {
                throw malformed(network, lineNumber, line, null);
            }
        }

        if(hashes.isEmpty()) {
            throw new IllegalStateException("No checkpoints found for " + network);
        }

        int maxHeight = hashes.lastKey();
        if(lookback.isEmpty()) {
            throw new IllegalStateException("No lookback headers found for " + network);
        }
        if(lastLookbackHeight != maxHeight) {
            throw new IllegalStateException("Lookback headers for " + network + " end at height " + lastLookbackHeight + ", expected " + maxHeight);
        }
        if(!lookback.get(lookback.size() - 1).getHash().equals(hashes.get(maxHeight))) {
            throw new IllegalStateException("Lookback headers for " + network + " do not end at checkpoint height " + maxHeight);
        }
        int requiredLookback = maxHeight >= HeaderChainState.DGW3_START_HEIGHT - 1 ? LOOKBACK_DGW3 : Math.min(LOOKBACK_DGW, maxHeight);
        if(lookback.size() < requiredLookback) {
            throw new IllegalStateException("Only " + lookback.size() + " lookback headers for " + network + ", need " + requiredLookback);
        }

        return new HeaderCheckpoints(network, hashes, bits, lookback);
    }

    private static IllegalStateException malformed(Network network, int lineNumber, String line, Throwable cause) {
        return new IllegalStateException("Malformed checkpoint for " + network + " at line " + lineNumber + ": " + line, cause);
    }

    /** The height of the last pinned header, or 0 for regtest (the genesis header). */
    public int getMaxHeight() {
        return maxHeight;
    }

    /** The pinned hash at a pinned height. */
    public Sha256Hash getHash(int height) {
        Sha256Hash hash = hashes.get(height);
        if(hash == null) {
            throw new IllegalArgumentException("Height " + height + " is not a pinned height for " + network);
        }
        //A live lookup would let a missing height fall through to the anchor; keep the lookup map authoritative.
        return hash;
    }

    /** The smallest pinned height greater than or equal to the given height. */
    public int getPinnedHeightAtOrAbove(int height) {
        if(height < 0 || height > maxHeight) {
            throw new IllegalArgumentException("Height " + height + " has no pinned height at or above it");
        }
        Integer pinned = new TreeMap<>(hashes).ceilingKey(height);
        if(pinned == null) {
            throw new IllegalArgumentException("Height " + height + " has no pinned height at or above it");
        }
        return pinned;
    }

    /**
     * The compact target recorded for the header immediately after the given pinned height. Groestlcoin retargets every
     * block, so forward validation uses the lookback headers instead; this is retained for callers that display the value.
     */
    public long getBitsAfter(int pinnedHeight) {
        Long compactBits = bits.get(pinnedHeight);
        if(compactBits == null) {
            throw new IllegalArgumentException("Height " + pinnedHeight + " is not a pinned height for " + network);
        }
        return compactBits;
    }

    /** A chain state anchored at the last pinned header, including the lookback headers needed for DGW validation. */
    public HeaderChainState newChainState() {
        if(lookbackHeaders.size() == 1 && maxHeight == 0) {
            return new HeaderChainState(0, hashes.get(0), lookbackHeaders);
        }
        return new HeaderChainState(maxHeight, hashes.get(maxHeight), lookbackHeaders);
    }
}
