package com.sparrowwallet.drongo.protocol;

import com.sparrowwallet.drongo.Network;
import com.sparrowwallet.drongo.Utils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class BlockHeaderTest {
    public static final String GENESIS_HEADER_HEX = "700000000000000000000000000000000000000000000000000000000000000000000000bb2866aaca46c4428ad08b57bc9d1493abaf64724b6c3052a7c8f958df68e93ced3d2b53ffff0f1e835b0300";
    public static final String MAINNET_6402816_HEADER_HEX = "000000208d2e0d26b2384c4ca91c589b0e6e0d4a81a41e88c0973d06ce57010000000000001ae9718eafa7fb480d39b64ba33d471a2887a2cebc6771c0dc990cac722339326d336be6ca011b7952f7d4";

    @Test
    public void testDecodeCompactBits() {
        Assertions.assertEquals(new BigInteger("ffff", 16).shiftLeft(208), Utils.decodeCompactBits(0x1d00ffffL));
        Assertions.assertEquals(new BigInteger("053894", 16).shiftLeft(160), Utils.decodeCompactBits(0x17053894L));
        Assertions.assertEquals(BigInteger.valueOf(0x123456), Utils.decodeCompactBits(0x03123456L));
        Assertions.assertEquals(BigInteger.valueOf(0x1234), Utils.decodeCompactBits(0x02123456L));
        Assertions.assertTrue(Utils.decodeCompactBits(0x1d80ffffL).signum() < 0);
    }

    @Test
    public void testEncodeCompactBits() {
        Assertions.assertEquals(0x00000000L, Utils.encodeCompactBits(Utils.decodeCompactBits(0x00123456L)));
        Assertions.assertEquals(0x01120000L, Utils.encodeCompactBits(Utils.decodeCompactBits(0x01123456L)));
        Assertions.assertEquals(0x02123400L, Utils.encodeCompactBits(Utils.decodeCompactBits(0x02123456L)));
        Assertions.assertEquals(0x03123456L, Utils.encodeCompactBits(Utils.decodeCompactBits(0x03123456L)));
        Assertions.assertEquals(0x05009234L, Utils.encodeCompactBits(Utils.decodeCompactBits(0x05009234L)));
        Assertions.assertEquals(0x20123456L, Utils.encodeCompactBits(Utils.decodeCompactBits(0x20123456L)));
        Assertions.assertEquals(0x02008000L, Utils.encodeCompactBits(BigInteger.valueOf(0x80)));
        Assertions.assertThrows(IllegalArgumentException.class, () -> Utils.encodeCompactBits(Utils.decodeCompactBits(0x1d80ffffL)));

        Assertions.assertEquals(0x1e0fffffL, Utils.encodeCompactBits(Network.MAINNET.getProofOfWorkLimit()));
        Assertions.assertEquals(0x1e00ffffL, Utils.encodeCompactBits(Network.TESTNET.getProofOfWorkLimit()));
        Assertions.assertEquals(0x2000ffffL, Utils.encodeCompactBits(Network.REGTEST.getProofOfWorkLimit()));
        Assertions.assertEquals(0x1e0377aeL, Utils.encodeCompactBits(Network.SIGNET.getProofOfWorkLimit()));
    }

    @Test
    public void testGenesisHeader() {
        Network.set(Network.MAINNET);

        BlockHeader blockHeader = new BlockHeader(Utils.hexToBytes(GENESIS_HEADER_HEX));
        Assertions.assertEquals("00000ac5927c594d49cc0bdb81759d0da8297eb614683d3acb62f0703b639023", blockHeader.getHash().toString());
        Assertions.assertEquals(0x1e0fffffL, blockHeader.getDifficultyTarget());
        Assertions.assertTrue(blockHeader.verifyProofOfWork());
    }

    @Test
    public void testMainnetHeader6402816() throws IOException {
        Network.set(Network.MAINNET);

        String line;
        try(java.io.InputStream inputStream = BlockHeaderTest.class.getResourceAsStream("/headers/grs-mainnet-window.txt")) {
            Assertions.assertNotNull(inputStream);
            line = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8).lines().findFirst().orElseThrow();
        }
        Assertions.assertEquals(MAINNET_6402816_HEADER_HEX, line);
        BlockHeader blockHeader = new BlockHeader(Utils.hexToBytes(line));
        Assertions.assertEquals("000000000000d40f92761320586f6b80457ce0022887e9ac86be69039058d17a", blockHeader.getHash().toString());
        Assertions.assertEquals(0x1b01cae6L, blockHeader.getDifficultyTarget());
        Assertions.assertTrue(blockHeader.verifyProofOfWork());
    }

    @Test
    public void testTamperedHeaderFailsProofOfWork() {
        Network.set(Network.MAINNET);

        byte[] tampered = Utils.hexToBytes(MAINNET_6402816_HEADER_HEX);
        tampered[79] ^= 0x01;
        BlockHeader blockHeader = new BlockHeader(tampered);
        Assertions.assertFalse(blockHeader.verifyProofOfWork());
    }

    @Test
    public void testTargetAboveProofOfWorkLimitFails() {
        Network.set(Network.MAINNET);

        BlockHeader genesis = new BlockHeader(Utils.hexToBytes(GENESIS_HEADER_HEX));
        BlockHeader blockHeader = new BlockHeader(genesis.getVersion(), genesis.getPrevBlockHash(), genesis.getMerkleRoot(), null, genesis.getTime(), 0x2100ffffL, genesis.getNonce());
        Assertions.assertFalse(blockHeader.verifyProofOfWork());
    }

    @AfterEach
    public void tearDown() throws Exception {
        Network.set(null);
    }
}
