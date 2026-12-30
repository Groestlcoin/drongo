package com.sparrowwallet.drongo;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class WatchWalletTest {

    @Test
    public void electrumP2PKH() {
        WatchWallet wallet = new WatchWallet("", "xpub661MyMwAqRbcFT5HwyRoP5hebbeRDvy2RGDTH2uxFyDPaf5FLtu4njuishddViQxTABZKzoWKuwpy6MsgfPvTw9pKnRGDL5eBxDejAGa1tJ");

        Assertions.assertEquals("FtQSq4PUsvZrFCh4eXuTDL94EaMNCMEBSq", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("FbuvFemtixyWmhmrsHEXX9osa9dj17XiG8", wallet.getReceivingAddress(1).toString());
        Assertions.assertEquals("FhrkniQLb6wAg13ydAEJZBPiJZg3h4b8Wt", wallet.getChangeAddress(0).toString());
    }

    @Test
    public void iancolemanP2PKH() {
        WatchWallet wallet = new WatchWallet("", "xpub6EEznxrqoN5HUXfD3QC3B8Vjw8Lj9UnRj17uTzNaBnEYN5xgwe6Un46Z443sSTBP2bzLZuDzygkdD1FtVWSexFmg4yAuCTxE2HxXFvEgPrt/*");

        Assertions.assertEquals("FbKKomV6YSnXedF8kwAdrrUL6Zf87owdxH", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("FkoDeuNFeHu68go8ikYsfUUQWZbT3QHzQZ", wallet.getReceivingAddress(1).toString());
    }

    @Test
    public void electrumP2WPKH() {
        WatchWallet wallet = new WatchWallet("", "zpub6njbcfTHEfK4U96Z8dBaTULdb1LGWMtj73yYZ76kfmE9nuf3KhNSsXfzDefz5KV6TreWjnQbgvnSmSttudzTugesV2HFunYu7gWYJSBc2dF");

        Assertions.assertEquals("grs1q4s5v0u9qmmcp25mnr3mfzhyftjzw8mccavj6hg", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("grs1qffy90ge6wljh53t07q4al2pgsmuqgy48nj2xhp", wallet.getReceivingAddress(1).toString());
        Assertions.assertEquals("grs1q87fg9yjxratt4hemjn0m4re97n2p39ssa96k45", wallet.getChangeAddress(0).toString());
    }

    @Test
    public void iancolemanP2SHP2WPKH() {
        WatchWallet wallet = new WatchWallet("", "ypub6Zken22QbjfomRUXki5v4ndP6T1DEtaBhGGZBvR4ocoooM44dFmnF8DyFmvcK76TKnuvdFfaPnicVvTAPdqEcbuEfKEqfnRoUjSkT7mSKms/*");

        Assertions.assertEquals("34SgiHwNwJt3nYCVUQcgJWhefVRBV234co", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("3MgPnbF6UYM3FBhZWXoL2ebLPEa3xo5Wuc", wallet.getReceivingAddress(1).toString());
    }

    @Test
    public void bip84P2WPKH() {
        WatchWallet wallet = new WatchWallet("", "zpub6rFR7y4Q2AijBEqTUquhVz398htDFrtymD9xYYfG1m4wAcvPhXNfE3EfH1r1ADqtfSdVCToUG868RvUUkgDKf31mGDtKsAYz2oz2AHsbxPu");

        Assertions.assertEquals("grs1qcr8te4kr609gcawutmrza0j4xv80jy8zv7xgaa", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("grs1qnjg0jd8228aq7egyzacy8cys3knf9xvryj2guf", wallet.getReceivingAddress(1).toString());
        Assertions.assertEquals("grs1q8c6fshw2dlwun7ekn9qwf37cu2rn755uufamq7", wallet.getChangeAddress(0).toString());
    }

    @Test
    public void redditP2SHP2WPKH() {
        WatchWallet wallet = new WatchWallet("", "ypub6XiW9nhToS1gjVsFKzgmtWZuqo6V1YY7xaCns37aR3oYhFyAsTehAqV1iW2UCNtgWFQFkz3aNSZZbkfe5d1tD8MzjZuFJQn2XnczssSjwXh");

        Assertions.assertEquals("34TBBnwqv338BT6BVnTKqziFq8HWZygDLE", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("35Jhf9LGCpb1ihJjWH7uLZ8othr1gb6Mag", wallet.getChangeAddress(0).toString());
    }

    @Test
    public void electrumP2WSHMulti() {
        WatchWallet wallet = new WatchWallet("", "wsh(multi(2,xpub699B7APGMoPLUrvPsXiBFrJRV8sTHDBHptpHSH36aESP5SLYs4VcEotnX1EvvA5ZoKF2rZ24Wh4U5ALxM21CfL5Kcj6Tu41PjRr2KGPBeBi/0/*,xpub6Ds1jx5qxAtdczVBnJfHeGgpspzYuxnXHXLCoPZFFyyMoKJ7zzLgcERB1t7eDV1UuBQL1UKNxHFvcMJ7Zj6D2amdaA8gb21cZSXPruJGjQ2/0/*))");

        Assertions.assertEquals("grs1q2jxsrw70ug8jgskmhynvs49h3q5h8fglkdl3trvrc6wsde07wuzqxe6tdt", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("grs1qzw9j02k6l7z598edcgjh5mks507xevhk34rmnerxv45ptsluf0pqtaygra", wallet.getChangeAddress(0).toString());
    }

    @Test
    public void electrumP2WSHMulti2() {
        WatchWallet wallet = new WatchWallet("", "wsh(multi(2,Zpub6yhnqjTYE82fc2U1UukQW6qEYsCcNoqsyPWPvL6Qi22YopXv8nD1a44zN87aUQcJr4YdE6DJKEA4xuBr5dzBQHZCBsbiUH7NAcFBgM7M2s5/0/*,Zpub74eXjdXzGCRsixpRAZT3U8ssQ15uhUa1dCFdRJvY3L2qo18He71qWUfpxfbL9e2EYuWKe1tH7qzgUSRVTAektLDVRKwCbAtyRW5j2zL3JXb/0/*))");

        Assertions.assertEquals("grs1qa842ug2njv36ycnhq8wjcg6wxjv7p7h4v0tnl40u6nfxxxffyjnq656dvp", wallet.getReceivingAddress(0).toString());
        Assertions.assertEquals("grs1q3auk6c8f77dda0w8y9dz4yd3wqhkf4eufzk8x2quszvzzcyjk6rq8eprwf", wallet.getChangeAddress(0).toString());
    }

    @Test
    public void electrumP2WSHMultiSingle() {
        WatchWallet wallet = new WatchWallet("", "wsh(multi(2,xpub699B7APGMoPLUrvPsXiBFrJRV8sTHDBHptpHSH36aESP5SLYs4VcEotnX1EvvA5ZoKF2rZ24Wh4U5ALxM21CfL5Kcj6Tu41PjRr2KGPBeBi/0/0,xpub6Ds1jx5qxAtdczVBnJfHeGgpspzYuxnXHXLCoPZFFyyMoKJ7zzLgcERB1t7eDV1UuBQL1UKNxHFvcMJ7Zj6D2amdaA8gb21cZSXPruJGjQ2/0/0))");
        Assertions.assertEquals("grs1q2jxsrw70ug8jgskmhynvs49h3q5h8fglkdl3trvrc6wsde07wuzqxe6tdt", wallet.getAddress(wallet.getOutputDescriptor().getChildDerivation()).toString());
    }

    @Test
    public void initialiseAddressesMultiple() {
        WatchWallet wallet = new WatchWallet("", "wsh(multi(2,xpub699B7APGMoPLUrvPsXiBFrJRV8sTHDBHptpHSH36aESP5SLYs4VcEotnX1EvvA5ZoKF2rZ24Wh4U5ALxM21CfL5Kcj6Tu41PjRr2KGPBeBi/0/*,xpub6Ds1jx5qxAtdczVBnJfHeGgpspzYuxnXHXLCoPZFFyyMoKJ7zzLgcERB1t7eDV1UuBQL1UKNxHFvcMJ7Zj6D2amdaA8gb21cZSXPruJGjQ2/0/*))");
        wallet.initialiseAddresses();

        Assertions.assertTrue(wallet.containsAddress(wallet.getReceivingAddress(0)));
        Assertions.assertTrue(wallet.containsAddress(wallet.getChangeAddress(0)));
        Assertions.assertTrue(wallet.containsAddress(wallet.getReceivingAddress(500)));
    }

    @Test
    public void initialiseAddressesSingle() {
        WatchWallet wallet = new WatchWallet("", "wsh(multi(2,xpub699B7APGMoPLUrvPsXiBFrJRV8sTHDBHptpHSH36aESP5SLYs4VcEotnX1EvvA5ZoKF2rZ24Wh4U5ALxM21CfL5Kcj6Tu41PjRr2KGPBeBi/0/0,xpub6Ds1jx5qxAtdczVBnJfHeGgpspzYuxnXHXLCoPZFFyyMoKJ7zzLgcERB1t7eDV1UuBQL1UKNxHFvcMJ7Zj6D2amdaA8gb21cZSXPruJGjQ2/0/0))");
        wallet.initialiseAddresses();

        Assertions.assertTrue(wallet.containsAddress(wallet.getAddress(wallet.getOutputDescriptor().getChildDerivation())));
    }
}
