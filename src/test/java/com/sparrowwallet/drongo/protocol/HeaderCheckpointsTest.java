package com.sparrowwallet.drongo.protocol;

import com.sparrowwallet.drongo.Network;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class HeaderCheckpointsTest {
    //Groestlcoin mainnet block 2015, the last header of the first 2016-block checkpoint period
    private static final String MAINNET_FIRST_PIN = "000000000407c209618f3657f94907e79fb31d303c8190007d1185b91cb4f396";
    private static final String MAINNET_SECOND_PIN = "0000000000a82ae6eb661e3cdd3e81ce5f683d8cf12738e2ff1a49df57d0b9ad";

    @Test
    public void testMainnetCheckpoints() {
        HeaderCheckpoints checkpoints = Network.MAINNET.getHeaderCheckpoints();
        Assertions.assertEquals(MAINNET_FIRST_PIN, checkpoints.getHash(2015).toString());
        Assertions.assertEquals(MAINNET_SECOND_PIN, checkpoints.getHash(4031).toString());
        Assertions.assertEquals(0x1c0882e2L, checkpoints.getBitsAfter(2015));
        Assertions.assertEquals(0, (checkpoints.getMaxHeight() + 1) % HeaderChainState.RETARGET_INTERVAL);
        Assertions.assertEquals(6402815, checkpoints.getMaxHeight());
        Assertions.assertTrue(checkpoints.getMaxHeight() > 950000, "Mainnet checkpoints end at " + checkpoints.getMaxHeight());
    }

    @Test
    public void testEverySupportedNetworkResourceParses() {
        for(Network network : Network.supportedValues()) {
            HeaderCheckpoints checkpoints = network.getHeaderCheckpoints();
            int maxHeight = checkpoints.getMaxHeight();
            Assertions.assertTrue(maxHeight == 0 || (maxHeight + 1) % HeaderChainState.RETARGET_INTERVAL == 0, network.getName());
            Assertions.assertDoesNotThrow(() -> checkpoints.getHash(maxHeight), network.getName());
            Assertions.assertDoesNotThrow(() -> checkpoints.getBitsAfter(maxHeight), network.getName());

            HeaderChainState chainState = checkpoints.newChainState();
            Assertions.assertEquals(maxHeight, chainState.getHeight(), network.getName());
            Assertions.assertEquals(checkpoints.getHash(maxHeight), chainState.getHash(), network.getName());
        }

        Assertions.assertThrows(UnsupportedOperationException.class, () -> Network.TESTNET5.getHeaderCheckpoints());
    }

    @Test
    public void testPinnedHeightAtOrAbove() {
        HeaderCheckpoints checkpoints = Network.MAINNET.getHeaderCheckpoints();
        Assertions.assertEquals(2015, checkpoints.getPinnedHeightAtOrAbove(0));
        Assertions.assertEquals(2015, checkpoints.getPinnedHeightAtOrAbove(1));
        Assertions.assertEquals(2015, checkpoints.getPinnedHeightAtOrAbove(2015));
        Assertions.assertEquals(4031, checkpoints.getPinnedHeightAtOrAbove(2016));
        Assertions.assertEquals(4031, checkpoints.getPinnedHeightAtOrAbove(4031));
        Assertions.assertEquals(6047, checkpoints.getPinnedHeightAtOrAbove(4032));

        int maxHeight = checkpoints.getMaxHeight();
        Assertions.assertEquals(maxHeight, checkpoints.getPinnedHeightAtOrAbove(maxHeight));
        Assertions.assertEquals(maxHeight, checkpoints.getPinnedHeightAtOrAbove(maxHeight - HeaderChainState.RETARGET_INTERVAL + 1));
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getPinnedHeightAtOrAbove(maxHeight + 1));
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getPinnedHeightAtOrAbove(-1));
    }

    @Test
    public void testUnpinnedHeightRejected() {
        HeaderCheckpoints checkpoints = Network.MAINNET.getHeaderCheckpoints();
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getHash(2014));
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getHash(2016));
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getHash(checkpoints.getMaxHeight() + HeaderChainState.RETARGET_INTERVAL));
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getBitsAfter(2016));
    }

    @Test
    public void testRegtestAnchorsAtGenesis() {
        HeaderCheckpoints checkpoints = Network.REGTEST.getHeaderCheckpoints();
        Assertions.assertEquals(0, checkpoints.getMaxHeight());
        Assertions.assertEquals(Network.REGTEST.getGenesisHash(), checkpoints.getHash(0));
        Assertions.assertEquals(0x1e00ffffL, checkpoints.getBitsAfter(0));
        Assertions.assertEquals(0, checkpoints.getPinnedHeightAtOrAbove(0));
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getPinnedHeightAtOrAbove(1));
        Assertions.assertThrows(IllegalArgumentException.class, () -> checkpoints.getHash(2015));

        HeaderChainState chainState = checkpoints.newChainState();
        Assertions.assertEquals(0, chainState.getHeight());
        Assertions.assertEquals(Network.REGTEST.getGenesisHash(), chainState.getHash());
    }

    @Test
    public void testGenesisHeaders() {
        Network.set(Network.MAINNET);
        Assertions.assertEquals("00000ac5927c594d49cc0bdb81759d0da8297eb614683d3acb62f0703b639023", Network.MAINNET.getGenesisHash().toString());
        Assertions.assertEquals("000000ffbb50fc9898cdd36ec163e6ba23230164c0052a28876255b7dcf2cd36", Network.TESTNET.getGenesisHash().toString());
        Assertions.assertEquals("000000ffbb50fc9898cdd36ec163e6ba23230164c0052a28876255b7dcf2cd36", Network.REGTEST.getGenesisHash().toString());
        Assertions.assertEquals("0000007fcaa2a27993c6cde9e7818c254357af517b876ceba2f23592bb14ab31", Network.SIGNET.getGenesisHash().toString());
        Assertions.assertEquals("000000519399f41322d7a8c24bfdc409aa13a80160b43a57668c2ad62802fa5c", Network.TESTNET4.getGenesisHash().toString());
        Assertions.assertThrows(UnsupportedOperationException.class, Network.TESTNET5::getGenesisHash);

        for(Network network : Network.supportedValues()) {
            Network.set(network);
            Assertions.assertTrue(network.getGenesisHeader().verifyProofOfWork(), network.getName());
            Assertions.assertEquals(Sha256Hash.ZERO_HASH, network.getGenesisHeader().getPrevBlockHash(), network.getName());
            Network.set(null);
        }
    }

    @Test
    public void testMalformedCheckpointsRejected() {
        String genesisHex = com.sparrowwallet.drongo.Utils.bytesToHex(Network.MAINNET.getGenesisHeader().bitcoinSerialize());
        String valid = "pin 0 " + Network.MAINNET.getGenesisHash() + " 1e0fffff\nheader 0 " + genesisHex + "\n";

        Assertions.assertDoesNotThrow(() -> parse(valid));
        Assertions.assertThrows(IllegalStateException.class, () -> parse("pin 0 00 1e0fffff\nheader 0 " + genesisHex));
        Assertions.assertThrows(IllegalStateException.class, () -> parse("pin 0 " + Network.MAINNET.getGenesisHash() + "\nheader 0 " + genesisHex));
        Assertions.assertThrows(IllegalStateException.class, () -> parse("pin 0 " + Network.MAINNET.getGenesisHash() + " 1e0fffff extra\nheader 0 " + genesisHex));
        Assertions.assertThrows(IllegalStateException.class, () -> parse("pin 0 " + Network.MAINNET.getGenesisHash().toString().replace('0', 'z') + " 1e0fffff\nheader 0 " + genesisHex));
        Assertions.assertThrows(IllegalStateException.class, () -> parse("pin 0 " + Network.MAINNET.getGenesisHash() + " 1e0fffff\nheader 0 " + "00".repeat(80)));
        Assertions.assertThrows(IllegalStateException.class, () -> parse("pin 0 " + Network.MAINNET.getGenesisHash() + " 1e0fffff"));
        Assertions.assertThrows(IllegalStateException.class, () -> parse(""));
    }

    private static HeaderCheckpoints parse(String content) throws IOException {
        return HeaderCheckpoints.parse(Network.MAINNET, new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));
    }

    @AfterEach
    public void tearDown() throws Exception {
        Network.set(null);
    }
}
