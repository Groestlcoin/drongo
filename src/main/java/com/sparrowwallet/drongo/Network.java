package com.sparrowwallet.drongo;

import com.sparrowwallet.drongo.protocol.BlockHeader;
import com.sparrowwallet.drongo.protocol.HeaderCheckpoints;
import com.sparrowwallet.drongo.protocol.Sha256Hash;

import java.math.BigInteger;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public enum Network {
    MAINNET("mainnet", "Mainnet", "mainnet", 36, "F", 5, "3", "grs", "grssp", "grsspscan", "grsspspend", ExtendedKey.Header.xprv, ExtendedKey.Header.xpub, 128, 1441, 17),
    TESTNET("testnet", "Testnet3", "testnet3", 111, "mn", 196, "2", "tgrs", "tgrssp", "tgrsspscan", "tgrsspspend", ExtendedKey.Header.tprv, ExtendedKey.Header.tpub, 239, 17766, 1),
    REGTEST("regtest", "Regtest", "regtest", 111, "mn", 196, "2", "grsrt", "grssprt", "grssprtscan", "grssprtspend", ExtendedKey.Header.tprv, ExtendedKey.Header.tpub, 239, 18443, 1),
    SIGNET("signet", "Signet", "signet", 111, "mn", 196, "2", "tgrs", "tgrssp", "tgrsspscan", "tgrsspspend", ExtendedKey.Header.tprv, ExtendedKey.Header.tpub, 239, 31441, 1),
    TESTNET4("testnet4", "Testnet4", "testnet4", 111, "mn", 196, "2", "tgrs", "tgrssp", "tgrsspscan", "tgrsspspend", ExtendedKey.Header.tprv, ExtendedKey.Header.tpub, 239, 41441, 1),
    //Groestlcoin Core has no testnet5. Retain the constant for upstream API compatibility, but it is not a supported network.
    TESTNET5("testnet5", "Testnet5", "testnet5", 111, "mn", 196, "2", "tgrs", "tgrssp", "tgrsspscan", "tgrsspspend", ExtendedKey.Header.tprv, ExtendedKey.Header.tpub, 239, 41441, 1);

    public static final String BLOCK_HEIGHT_PROPERTY = "com.sparrowwallet.blockHeight";
    private static final Network[] CANONICAL_VALUES = new Network[]{MAINNET, TESTNET, REGTEST, SIGNET};
    private static final Network[] SUPPORTED_VALUES = new Network[]{MAINNET, TESTNET, REGTEST, SIGNET, TESTNET4};

    Network(String name, String displayName, String home, int p2pkhAddressHeader, String p2pkhAddressPrefix, int p2shAddressHeader, String p2shAddressPrefix, String bech32AddressHrp, String spAddressHrp, String spScanKeyHrp, String spSpendKeyHrp, ExtendedKey.Header xprvHeader, ExtendedKey.Header xpubHeader, int dumpedPrivateKeyHeader, int defaultPort, int coinType) {
        this.name = name;
        this.displayName = displayName;
        this.home = home;
        this.p2pkhAddressHeader = p2pkhAddressHeader;
        this.p2pkhAddressPrefix = p2pkhAddressPrefix;
        this.p2shAddressHeader = p2shAddressHeader;
        this.p2shAddressPrefix = p2shAddressPrefix;
        this.bech32AddressHrp = bech32AddressHrp;
        this.spAddressHrp = spAddressHrp;
        this.spScanKeyHrp = spScanKeyHrp;
        this.spSpendKeyHrp = spSpendKeyHrp;
        this.xprvHeader = xprvHeader;
        this.xpubHeader = xpubHeader;
        this.dumpedPrivateKeyHeader = dumpedPrivateKeyHeader;
        this.defaultPort = defaultPort;
        this.coinType = coinType;
    }

    private final String name;
    private final String displayName;
    private final String home;
    private final int p2pkhAddressHeader;
    private final String p2pkhAddressPrefix;
    private final int p2shAddressHeader;
    private final String p2shAddressPrefix;
    private final String bech32AddressHrp;
    private final String spAddressHrp;
    private final String spScanKeyHrp;
    private final String spSpendKeyHrp;
    private final ExtendedKey.Header xprvHeader;
    private final ExtendedKey.Header xpubHeader;
    private final int dumpedPrivateKeyHeader;
    private final int defaultPort;
    private final int coinType;

    private static Network currentNetwork;
    private static final Map<Network, BlockHeader> GENESIS_HEADERS = new EnumMap<>(Network.class);

    public String getName() {
        return name;
    }

    public String getCapitalizedName() {
        return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }

    public String toDisplayString() {
        return displayName;
    }

    public String getHome() {
        return home;
    }

    public int getP2PKHAddressHeader() {
        return p2pkhAddressHeader;
    }

    public int getP2SHAddressHeader() {
        return p2shAddressHeader;
    }

    public String getBech32AddressHRP() {
        return bech32AddressHrp;
    }

    public String getSilentPaymentsAddressHrp() {
        return spAddressHrp;
    }

    public String getSilentPaymentsScanKeyHrp() {
        return spScanKeyHrp;
    }

    public String getSilentPaymentsSpendKeyHrp() {
        return spSpendKeyHrp;
    }

    public ExtendedKey.Header getXprvHeader() {
        return xprvHeader;
    }

    public ExtendedKey.Header getXpubHeader() {
        return xpubHeader;
    }

    public int getDumpedPrivateKeyHeader() {
        return dumpedPrivateKeyHeader;
    }

    public int getDefaultPort() {
        return defaultPort;
    }

    /**
     * The BIP-44 / SLIP-0044 coin type for this network: 17 for Groestlcoin mainnet, and 1 for the test networks.
     */
    public int getCoinType() {
        return coinType;
    }

    /**
     * The maximum (easiest) allowed difficulty target for this network, decoded from the consensus powLimit compact bits.
     */
    public BigInteger getProofOfWorkLimit() {
        if(this == REGTEST) {
            return Utils.decodeCompactBits(0x2000ffffL);
        } else if(this == SIGNET) {
            return Utils.decodeCompactBits(0x1e0377aeL);
        } else if(this == MAINNET) {
            return Utils.decodeCompactBits(0x1e0fffffL);
        }

        return Utils.decodeCompactBits(0x1e00ffffL);
    }

    /**
     * The network's genesis block header, parsed from its compiled-in serialization on first use.
     */
    public BlockHeader getGenesisHeader() {
        if(!isSupported()) {
            throw new UnsupportedOperationException(this + " is not supported by Groestlcoin");
        }

        synchronized(GENESIS_HEADERS) {
            return GENESIS_HEADERS.computeIfAbsent(this, network -> new BlockHeader(Utils.hexToBytes(network.getGenesisHeaderHex())));
        }
    }

    public Sha256Hash getGenesisHash() {
        return getGenesisHeader().getHash();
    }

    private String getGenesisHeaderHex() {
        return switch(this) {
            case MAINNET -> "700000000000000000000000000000000000000000000000000000000000000000000000bb2866aaca46c4428ad08b57bc9d1493abaf64724b6c3052a7c8f958df68e93ced3d2b53ffff0f1e835b0300";
            case TESTNET -> "030000000000000000000000000000000000000000000000000000000000000000000000bb2866aaca46c4428ad08b57bc9d1493abaf64724b6c3052a7c8f958df68e93c02a8d455ffff001e950a6400";
            case REGTEST -> "030000000000000000000000000000000000000000000000000000000000000000000000bb2866aaca46c4428ad08b57bc9d1493abaf64724b6c3052a7c8f958df68e93c02a8d455ffff001e950a6400";
            case SIGNET -> "030000000000000000000000000000000000000000000000000000000000000000000000bb2866aaca46c4428ad08b57bc9d1493abaf64724b6c3052a7c8f958df68e93c60dfba5fffff001e02f0df00";
            case TESTNET4 -> "030000000000000000000000000000000000000000000000000000000000000000000000bb2866aaca46c4428ad08b57bc9d1493abaf64724b6c3052a7c8f958df68e93c5c6dd966ffff001e75f66200";
            case TESTNET5 -> throw new UnsupportedOperationException("Testnet5 is not supported by Groestlcoin");
        };
    }

    /**
     * The pinned header hashes compiled in for this network.
     */
    public HeaderCheckpoints getHeaderCheckpoints() {
        if(!isSupported()) {
            throw new UnsupportedOperationException(this + " is not supported by Groestlcoin");
        }

        return HeaderCheckpoints.get(this);
    }

    public boolean isSupported() {
        return this != TESTNET5;
    }

    public static Network[] supportedValues() {
        return SUPPORTED_VALUES;
    }

    public boolean hasP2PKHAddressPrefix(String address) {
        for(String prefix : p2pkhAddressPrefix.split("")) {
            if(address.startsWith(prefix)) {
                return true;
            }
        }

        return false;
    }

    public boolean hasP2SHAddressPrefix(String address) {
        return address.startsWith(p2shAddressPrefix);
    }

    public static Network get() {
        if(currentNetwork == null) {
            currentNetwork = MAINNET;
        }

        return currentNetwork;
    }

    public static Network getCanonical() {
        return get() == TESTNET4 || get() == TESTNET5 ? TESTNET : get();
    }

    public static Network[] canonicalValues() {
        return CANONICAL_VALUES;
    }

    public static void set(Network network) {
        if(currentNetwork != null && network != currentNetwork && !isTest()) {
            throw new IllegalStateException("Network already set to " + currentNetwork.getName());
        }

        currentNetwork = network;
    }

    private static boolean isTest() {
        return System.getProperty("org.gradle.test.worker") != null;
    }

    @Override
    public String toString() {
        return getName();
    }
}
