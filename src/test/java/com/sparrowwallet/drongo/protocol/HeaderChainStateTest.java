package com.sparrowwallet.drongo.protocol;

import com.sparrowwallet.drongo.Network;
import com.sparrowwallet.drongo.Utils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class HeaderChainStateTest {
    private static final int MAINNET_DGW_START_HEIGHT = 2000;
    private static final int MAINNET_DGW_ANCHOR_HEIGHT = 2119;
    private static final int TESTNET_MINDIFF_START_HEIGHT = 4661220;
    private static final int TESTNET_MINDIFF_ANCHOR_HEIGHT = 4661339;

    @Test
    public void testMainnetDgw3WindowAboveCheckpoint() throws IOException {
        Network.set(Network.MAINNET);

        List<BlockHeader> headers = readHeaders("/headers/grs-mainnet-window.txt");
        HeaderCheckpoints checkpoints = Network.MAINNET.getHeaderCheckpoints();
        Assertions.assertEquals(6402815, checkpoints.getMaxHeight());

        HeaderChainState chainState = checkpoints.newChainState();
        for(BlockHeader header : headers) {
            chainState.add(header);
        }

        Assertions.assertEquals(checkpoints.getMaxHeight() + headers.size(), chainState.getHeight());
        Assertions.assertEquals(headers.getLast().getHash(), chainState.getHash());
        Assertions.assertTrue(chainState.getChainWork().signum() > 0);
    }

    @Test
    public void testMainnetDgwWindowBelowHeight100000() throws IOException {
        Network.set(Network.MAINNET);

        List<BlockHeader> all = readHeaders("/headers/grs-mainnet-dgw-window.txt");
        List<BlockHeader> lookback = all.subList(0, 120);
        Assertions.assertEquals(MAINNET_DGW_ANCHOR_HEIGHT, MAINNET_DGW_START_HEIGHT + lookback.size() - 1);
        HeaderChainState chainState = new HeaderChainState(MAINNET_DGW_ANCHOR_HEIGHT, lookback.getLast().getHash(), lookback);
        for(BlockHeader header : all.subList(120, all.size())) {
            chainState.add(header);
        }

        Assertions.assertEquals(MAINNET_DGW_START_HEIGHT + all.size() - 1, chainState.getHeight());
        Assertions.assertEquals(all.getLast().getHash(), chainState.getHash());
    }

    @Test
    public void testTestnetMinimumDifficultyWindowAccepted() throws IOException {
        Network.set(Network.TESTNET);

        List<BlockHeader> all = readHeaders("/headers/grs-testnet-mindiff-window.txt");
        List<BlockHeader> lookback = all.subList(0, 120);
        HeaderChainState chainState = new HeaderChainState(TESTNET_MINDIFF_ANCHOR_HEIGHT, lookback.getLast().getHash(), lookback);

        long powLimitBits = Utils.encodeCompactBits(Network.TESTNET.getProofOfWorkLimit());
        int minimumDifficultyHeaders = 0;
        for(BlockHeader header : all.subList(120, all.size())) {
            if(header.getDifficultyTarget() == powLimitBits) {
                minimumDifficultyHeaders++;
            }
            chainState.add(header);
        }

        Assertions.assertTrue(minimumDifficultyHeaders > 0);
        Assertions.assertEquals(TESTNET_MINDIFF_START_HEIGHT + all.size() - 1, chainState.getHeight());
        Assertions.assertEquals(all.getLast().getHash(), chainState.getHash());
    }

    @Test
    public void testUnlinkedHeaderRejected() throws IOException {
        Network.set(Network.MAINNET);

        List<BlockHeader> headers = readHeaders("/headers/grs-mainnet-window.txt");
        HeaderChainState chainState = Network.MAINNET.getHeaderCheckpoints().newChainState();
        chainState.add(headers.get(0));
        VerificationException e = Assertions.assertThrows(VerificationException.class, () -> chainState.add(headers.get(2)));
        Assertions.assertTrue(e.getMessage().contains("does not link to the previous header"));
    }

    @Test
    public void testTamperedHeaderFailsProofOfWork() throws IOException {
        Network.set(Network.MAINNET);

        byte[] tampered = readHeaders("/headers/grs-mainnet-window.txt").get(0).bitcoinSerialize();
        tampered[79] ^= 0x01;
        BlockHeader header = new BlockHeader(tampered);
        HeaderChainState chainState = Network.MAINNET.getHeaderCheckpoints().newChainState();
        VerificationException e = Assertions.assertThrows(VerificationException.class, () -> chainState.add(header));
        Assertions.assertTrue(e.getMessage().contains("proof of work") || e.getMessage().contains("difficulty target"));
    }

    @Test
    public void testWrongDifficultyTargetRejected() throws IOException {
        Network.set(Network.MAINNET);

        byte[] raw = readHeaders("/headers/grs-mainnet-window.txt").get(0).bitcoinSerialize();
        raw[72] ^= 0x01;
        BlockHeader header = new BlockHeader(raw);
        HeaderChainState chainState = Network.MAINNET.getHeaderCheckpoints().newChainState();
        VerificationException e = Assertions.assertThrows(VerificationException.class, () -> chainState.add(header));
        Assertions.assertTrue(e.getMessage().contains("difficulty target"), e.getMessage());
    }

    @Test
    public void testRequiredLookbackRejected() throws IOException {
        Network.set(Network.MAINNET);

        BlockHeader first = readHeaders("/headers/grs-mainnet-dgw-window.txt").get(0);
        Assertions.assertThrows(IllegalArgumentException.class, () -> new HeaderChainState(6402815, first.getHash(), List.of(first)));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new HeaderChainState(6402815, first.getHash(), List.of()));
        List<BlockHeader> lookback = readHeaders("/headers/grs-mainnet-window.txt").subList(0, 24);
        Assertions.assertThrows(IllegalArgumentException.class, () -> new HeaderChainState(6402815, lookback.getLast().getHash(), List.of(lookback.get(0))));
    }

    @Test
    public void testRegtestStartsAtGenesis() {
        Network.set(Network.REGTEST);

        HeaderChainState chainState = Network.REGTEST.getHeaderCheckpoints().newChainState();
        Assertions.assertEquals(0, chainState.getHeight());
        Assertions.assertEquals(Network.REGTEST.getGenesisHash(), chainState.getHash());
        Assertions.assertEquals(BigInteger.ZERO, chainState.getChainWork());
    }

    @Test
    public void testWorkIsInverselyRelatedToTarget() {
        Network.set(Network.MAINNET);

        BigInteger easier = HeaderChainState.getWork(0x1e0fffffL);
        BigInteger harder = HeaderChainState.getWork(0x1d00ffffL);
        Assertions.assertTrue(easier.signum() > 0);
        Assertions.assertTrue(harder.compareTo(easier) > 0);
    }

    private static List<BlockHeader> readHeaders(String resource) throws IOException {
        List<BlockHeader> headers = new ArrayList<>();
        try(InputStream inputStream = HeaderChainStateTest.class.getResourceAsStream(resource)) {
            Assertions.assertNotNull(inputStream, "Missing test resource " + resource);
            try(BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                while((line = reader.readLine()) != null) {
                    if(!line.isBlank()) {
                        headers.add(new BlockHeader(Utils.hexToBytes(line.trim())));
                    }
                }
            }
        }
        return headers;
    }

    @AfterEach
    public void tearDown() throws Exception {
        Network.set(null);
    }
}
