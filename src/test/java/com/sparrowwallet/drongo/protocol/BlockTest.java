package com.sparrowwallet.drongo.protocol;

import com.sparrowwallet.drongo.Network;
import com.sparrowwallet.drongo.Utils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class BlockTest {
    @Test
    public void testRegtestBlock() {
        Network.set(Network.REGTEST);

        String hex = "0000002036cdf2dcb7556287282a05c064012323bae663c16ed3cd9898fc50bbff0000002505d4fa7a895b5209c25adc30cbc5855ddb833cc81901fa1e63cc13786e7da2580c356bffff00208f00000001020000000001010000000000000000000000000000000000000000000000000000000000000000ffffffff025100feffffff0200002cd6e215000016001475cf396b006865856af22d2de5eb913db6938e180000000000000000266a24aa21a9ede2f61c3f71d1defd3fa999dfa36953755c690689799962b48bebd836974e8cf90120000000000000000000000000000000000000000000000000000000000000000000000000";
        Block block = new Block(Utils.hexToBytes(hex));
        Assertions.assertEquals("00df2d6771d433b17b0b9fd3eea8cc8a0a4b3672133ca2c694b4f53a489bf55e", block.getHash().toString());
        Assertions.assertEquals(1, block.getTransactions().size());
        Assertions.assertEquals(Sha256Hash.wrap("a27d6e7813cc631efa0119c83c83db5d85c5cb30dc5ac209525b897afad40525"), block.getTransactions().getFirst().getTxId());
    }

    @Test
    public void testRegtestBlockWithMultipleTransactions() {
        Network.set(Network.REGTEST);

        String hex = "000000207d62c90e7f3497ef9ac4c412fd3215d90949c54d3a8ce2ccb7ee94904dc271000caab38f0e801f4a7f8abd29b627932385904355815af819209f9a05d8660a252a0d356b1fb5081fa502000002020000000001010000000000000000000000000000000000000000000000000000000000000000ffffffff02017afeffffff028205c2eb0b0000001600141060604dbd6f3ec567b3ff8d86b6aca42a2faf0a0000000000000000266a24aa21a9ed1c4a13c66890dada6566eadc1faa07ce500ce3054bf15823676ed78ca35c56fc0120000000000000000000000000000000000000000000000000000000000000000079000000020000000001012505d4fa7a895b5209c25adc30cbc5855ddb833cc81901fa1e63cc13786e7da20000000000fdffffff027e1936d0e2150000160014adb21adb751a4149e42578625f9f85b16c398c8700e1f50500000000160014e5340aeb3f6c3e4f81f8460806c58f75f19ae9e402473044022061d6ea24894dfd38e441d8ae5dad53da55b25e4294b466c9812ccb132fec3a0f02204d384f6197e870c8118257913e9f0e460a6bf8c7ad1c239f1e2010c4931be6550121020f0c4a9f47344d81a83a941d9987ac93a9f918d9a83fbbd21794c6facd43e1162d000000";
        Block block = new Block(Utils.hexToBytes(hex));
        Assertions.assertEquals("0002e2f52c7d1dbb37dec2e9be0ec67015ec7bd10fba170876cfeec1676a77f8", block.getHash().toString());
        Assertions.assertEquals(2, block.getTransactions().size());
        Assertions.assertEquals("1f285ebf2be96d44c0b9ef48af208d1d29f3981f8c08138b1dbb780a8b3acd0b", block.getTransactions().get(0).getTxId().toString());
        Assertions.assertEquals("51b967c2400841cff3e0e397a26b3926e0f96b3706b06cfae2823ae5a9e5bc0b", block.getTransactions().get(1).getTxId().toString());
    }

    @AfterEach
    public void tearDown() throws Exception {
        Network.set(null);
    }
}
