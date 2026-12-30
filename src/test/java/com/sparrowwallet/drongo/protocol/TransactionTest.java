package com.sparrowwallet.drongo.protocol;

import com.sparrowwallet.drongo.KeyDerivation;
import com.sparrowwallet.drongo.Utils;
import com.sparrowwallet.drongo.address.Address;
import com.sparrowwallet.drongo.address.InvalidAddressException;
import com.sparrowwallet.drongo.crypto.ECKey;
import com.sparrowwallet.drongo.crypto.SchnorrSignature;
import com.sparrowwallet.drongo.policy.PolicyType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TransactionTest {
    private static final String P2PKH_SCRIPT = "76a914000000000000000000000000000000000000000088ac";
    private static final String PREV_TXID = "aa00000000000000000000000000000000000000000000000000000000000011";
    private static final String TWO_OUTPUT_TX = "0100000002fff7f7881a8099afa6940d42d1e7f6362bec38171ea3edf433541db4e4ad969f0000000000eeffffffef51e1b804cc89d182d279655c3aa89e815b1b309fe287d9b2b55d57b90ec68a0100000000ffffffff02202cb206000000001976a9148280b37df378db99f66f85c95a783a76ac7a6d5988ac9093510d000000001976a9143bde42dbee7e4dbe6a21b2d50ce2f0167faa815988ac11000000";

    private static final ECKey KEY_1 = ECKey.fromPrivate(Utils.hexToBytes("1111111111111111111111111111111111111111111111111111111111111111"));
    private static final ECKey KEY_2 = ECKey.fromPrivate(Utils.hexToBytes("2222222222222222222222222222222222222222222222222222222222222222"));

    @Test
    public void truncatedTransactionThrowsProtocolException() {
        Assertions.assertThrows(ProtocolException.class, () -> new Transaction(new byte[4]));

        byte[] serialized = Utils.hexToBytes(TWO_OUTPUT_TX);
        for(int length = 0; length < serialized.length; length++) {
            byte[] truncated = Arrays.copyOf(serialized, length);
            Assertions.assertThrows(ProtocolException.class, () -> new Transaction(truncated), "Truncating to " + length + "/" + serialized.length + " bytes must be rejected");
        }
    }

    @Test
    public void scriptLengthBeyondIntRangeThrowsProtocolException() {
        String scriptLenBeyondIntRange = "0200000001" + PREV_TXID + "01000000" + "fe00000080" + "ffffffff" + "0000000000";
        Exception e = Assertions.assertThrows(ProtocolException.class, () -> new Transaction(Utils.hexToBytes(scriptLenBeyondIntRange)));
        Assertions.assertTrue(e.getMessage().contains("Claimed value length too large: 2147483648"), e.getMessage());
    }

    @Test
    public void inputCountBeyondIntRangeThrowsProtocolException() {
        String inputCountBeyondIntRange = "02000000" + "fe00000080";
        Assertions.assertThrows(ProtocolException.class, () -> new Transaction(Utils.hexToBytes(inputCountBeyondIntRange)));

        String outputCountBeyondIntRange = "02000000" + "01" + PREV_TXID + "01000000" + "00" + "ffffffff" + "fe00000080";
        Assertions.assertThrows(ProtocolException.class, () -> new Transaction(Utils.hexToBytes(outputCountBeyondIntRange)));
    }

    @Test
    public void inputCountOfZeroInLongerEncodingThrowsProtocolException() {
        String outputs = "01" + "3930000000000000" + "1976a914000000000000000000000000000000000000000088ac";
        for(String inputCount : new String[] {"fd0000", "fe00000000", "ff0000000000000000"}) {
            String noInputs = "02000000" + inputCount + outputs + "00000000";
            Assertions.assertThrows(ProtocolException.class, () -> new Transaction(Utils.hexToBytes(noInputs)), "Input count " + inputCount);
        }

        String input = PREV_TXID + "01000000" + "00" + "ffffffff";
        String oneInput = "02000000" + "01" + input + outputs + "00000000";
        for(String inputCount : new String[] {"01", "fd0100", "fe01000000", "ff0100000000000000"}) {
            Transaction transaction = new Transaction(Utils.hexToBytes("02000000" + inputCount + input + outputs + "00000000"));
            Assertions.assertEquals(oneInput, Utils.bytesToHex(transaction.bitcoinSerialize()), "Input count " + inputCount);
            Assertions.assertEquals(transaction.getTxId(), new Transaction(transaction.bitcoinSerialize()).getTxId());
        }
    }

    @Test
    public void witnessPushCountBeyondIntRangeThrowsProtocolException() {
        String pushSizeBeyondIntRange = "02000000" + "0001" + "01" + PREV_TXID + "01000000" + "00" + "ffffffff" +
                "01" + "3930000000000000" + "1976a914000000000000000000000000000000000000000088ac" +
                "01" + "fe00000080";
        Assertions.assertThrows(ProtocolException.class, () -> new Transaction(Utils.hexToBytes(pushSizeBeyondIntRange)));
    }

    @Test
    public void trailingBytesAfterTransactionAreRejected() {
        Assertions.assertThrows(ProtocolException.class, () -> new Transaction(Utils.hexToBytes(TWO_OUTPUT_TX + "00")));
        Assertions.assertDoesNotThrow(() -> new Transaction(Utils.hexToBytes(TWO_OUTPUT_TX)), "The exact serialization must still parse");
    }

    @Test
    public void verifyRejectsExcessiveTotalOutputValue() {
        Transaction tx = new Transaction();
        tx.addInput(Sha256Hash.wrap(Utils.hexToBytes(PREV_TXID)), 0, new Script(new byte[0]));
        tx.addOutput(Transaction.MAX_SATOSHIS - 1, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));
        tx.addOutput(Transaction.MAX_SATOSHIS - 1, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));

        Assertions.assertThrows(VerificationException.ExcessiveValue.class, tx::verify);
    }

    @Test
    public void feeIsDerivedFromTheFundingTransactions() {
        Transaction funding = fundingTransaction(60000L, 40000L);
        Transaction spending = new Transaction();
        spending.addInput(funding.getTxId(), 0, new Script(new byte[0]));
        spending.addInput(funding.getTxId(), 1, new Script(new byte[0]));
        spending.addOutput(99800L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));

        Assertions.assertEquals(200L, spending.getFee(Map.of(funding.getTxId(), funding)::get));
    }

    @Test
    public void feeIsNullWhereAFundingTransactionIsMissing() {
        Transaction funding = fundingTransaction(60000L, 40000L);
        Transaction spending = new Transaction();
        spending.addInput(funding.getTxId(), 0, new Script(new byte[0]));
        spending.addInput(Sha256Hash.wrap(PREV_TXID), 0, new Script(new byte[0]));
        spending.addOutput(59800L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));

        Assertions.assertNull(spending.getFee(Map.of(funding.getTxId(), funding)::get));
    }

    @Test
    public void feeIsNullWhereAFundingTransactionDoesNotHaveTheOutput() {
        Transaction funding = fundingTransaction(60000L, 40000L);
        Transaction spending = new Transaction();
        spending.addInput(funding.getTxId(), 2, new Script(new byte[0]));
        spending.addOutput(59800L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));

        Assertions.assertNull(spending.getFee(Map.of(funding.getTxId(), funding)::get));
    }

    @Test
    public void feeIsNullWhereTheOutputsExceedTheInputs() {
        Transaction funding = fundingTransaction(60000L, 40000L);
        Transaction spending = new Transaction();
        spending.addInput(funding.getTxId(), 0, new Script(new byte[0]));
        spending.addOutput(60001L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));

        Assertions.assertNull(spending.getFee(Map.of(funding.getTxId(), funding)::get));
    }

    @Test
    public void feeIsNullWhereTheInputValuesOverflow() {
        Transaction funding = fundingTransaction(Long.MAX_VALUE, Long.MAX_VALUE);
        Transaction spending = new Transaction();
        spending.addInput(funding.getTxId(), 0, new Script(new byte[0]));
        spending.addInput(funding.getTxId(), 1, new Script(new byte[0]));
        spending.addOutput(1000L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));

        Assertions.assertNull(spending.getFee(Map.of(funding.getTxId(), funding)::get));
    }

    @Test
    public void coinbaseTransactionPaysNoFee() {
        Transaction coinbase = new Transaction();
        coinbase.addInput(Sha256Hash.ZERO_HASH, 0xFFFFFFFFL, new Script(new byte[0]));
        coinbase.addOutput(312500000L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));

        Assertions.assertEquals(0L, coinbase.getFee(txid -> null));
    }

    private Transaction fundingTransaction(long... values) {
        Transaction funding = new Transaction();
        funding.addInput(Sha256Hash.wrap(PREV_TXID), 0, new Script(new byte[0]));
        for(long value : values) {
            funding.addOutput(value, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));
        }
        return funding;
    }

    private static Transaction spendTransaction() {
        Transaction transaction = new Transaction();
        transaction.addInput(Sha256Hash.wrap(PREV_TXID), 0, new Script(new byte[0]));
        transaction.addInput(Sha256Hash.wrap(PREV_TXID), 1, new Script(new byte[0]));
        transaction.addOutput(100000L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));
        transaction.addOutput(200000L, new Script(Utils.hexToBytes(P2PKH_SCRIPT)));
        return transaction;
    }

    @Test
    public void legacySighashSignsAndVerifiesWithSingleSha256() {
        Transaction transaction = spendTransaction();
        Script script = ScriptType.P2PKH.getOutputScript(KEY_1.getPubKeyHash());
        Sha256Hash hash = transaction.hashForLegacySignature(0, script, SigHash.ALL);
        TransactionSignature signature = KEY_1.sign(hash, SigHash.ALL, TransactionSignature.Type.ECDSA);
        Assertions.assertTrue(KEY_1.verify(hash, signature));

        //A second signing with another GRS key must not verify against the first key
        Assertions.assertFalse(KEY_2.verify(hash, signature));
    }

    @Test
    public void witnessV0SighashTypesSignAndVerify() {
        Transaction transaction = spendTransaction();
        Script p2wpkh = ScriptType.P2WPKH.getOutputScript(KEY_1.getPubKey());
        Script p2wsh = ScriptType.P2WSH.getOutputScript(ScriptType.MULTISIG.getOutputScript(2, List.of(KEY_1, KEY_2, ECKey.fromPrivate(Utils.hexToBytes("3333333333333333333333333333333333333333333333333333333333333333")))));

        for(SigHash sigHash : new SigHash[] {SigHash.ALL, SigHash.NONE, SigHash.SINGLE, SigHash.ANYONECANPAY_ALL, SigHash.ANYONECANPAY_NONE, SigHash.ANYONECANPAY_SINGLE}) {
            for(Script script : List.of(p2wpkh, p2wsh)) {
                Sha256Hash hash = transaction.hashForWitnessSignature(0, script, 150000L, sigHash);
                TransactionSignature signature = KEY_1.sign(hash, sigHash, TransactionSignature.Type.ECDSA);
                Assertions.assertTrue(KEY_1.verify(hash, signature), sigHash + " " + ScriptType.getType(script));
            }
        }
    }

    @Test
    public void taprootSighashSignsAndVerifies() {
        Transaction transaction = spendTransaction();
        ECKey internalKey = KEY_1;
        ScriptType.P2TR.getOutputScript(PolicyType.SINGLE_HD, internalKey);

        Sha256Hash hash = transaction.hashForTaprootSignature(transaction.getOutputs(), 0, false, null, SigHash.DEFAULT, null);
        SchnorrSignature signature = internalKey.signSchnorr(hash);
        Assertions.assertTrue(internalKey.verify(hash, new TransactionSignature(signature, SigHash.DEFAULT)));
    }

    @Test
    public void addSpendingInputBuildsExpectedScriptTypes() throws NonStandardScriptException {
        Transaction transaction = new Transaction();
        transaction.setSegwitFlag(Transaction.DEFAULT_SEGWIT_FLAG);
        Script p2wpkhScript = ScriptType.P2WPKH.getOutputScript(PolicyType.SINGLE_HD, KEY_1);
        TransactionOutput prevOutput = new TransactionOutput(transaction, 150000L, p2wpkhScript);
        TransactionInput p2wpkhInput = ScriptType.P2WPKH.addSpendingInput(PolicyType.SINGLE_HD, transaction, prevOutput, KEY_1, TransactionSignature.dummy(TransactionSignature.Type.ECDSA));
        Assertions.assertEquals(2, p2wpkhInput.getWitness().getPushCount());

        Transaction multisigTx = spendTransaction();
        Script multisig = ScriptType.MULTISIG.getOutputScript(2, List.of(KEY_1, KEY_2));
        TransactionOutput multisigOutput = new TransactionOutput(multisigTx, 150000L, ScriptType.P2WSH.getOutputScript(multisig));
        Sha256Hash hash = multisigTx.hashForWitnessSignature(0, multisig, multisigOutput.getValue(), SigHash.ALL);
        TransactionSignature sig1 = KEY_1.sign(hash, SigHash.ALL, TransactionSignature.Type.ECDSA);
        TransactionSignature sig2 = KEY_2.sign(hash, SigHash.ALL, TransactionSignature.Type.ECDSA);
        Assertions.assertTrue(KEY_1.verify(hash, sig1));
        Assertions.assertTrue(KEY_2.verify(hash, sig2));
    }

    @Test
    public void serializationRoundTripPreservesTxidAndWtxid() {
        Transaction transaction = spendTransaction();
        transaction.setSegwitFlag(Transaction.DEFAULT_SEGWIT_FLAG);
        transaction.getInputs().get(0).setWitness(new TransactionWitness(transaction, List.of(Utils.hexToBytes("00"), KEY_1.getPubKey())));
        byte[] raw = transaction.bitcoinSerialize();
        Transaction parsed = new Transaction(raw);
        Assertions.assertEquals(transaction.getTxId(), parsed.getTxId());
        Assertions.assertEquals(transaction.getWTxId(), parsed.getWTxId());
        Assertions.assertArrayEquals(raw, parsed.bitcoinSerialize());
    }

    @Test
    public void signBip340() {
        ECKey privKey = ECKey.fromPrivate(Utils.hexToBytes("0000000000000000000000000000000000000000000000000000000000000003"));
        Assertions.assertEquals("F9308A019258C31049344F85F89D5229B531C845836F99B08601F113BCE036F9", Utils.bytesToHex(privKey.getPubKeyXCoord()).toUpperCase(Locale.ROOT));
        SchnorrSignature sig = privKey.signSchnorr(Sha256Hash.ZERO_HASH);
        Assertions.assertEquals("E907831F80848D1069A5371B402410364BDF1C5F8307B0084C55F1CE2DCA821525F66A4A85EA8B71E482A74F382D2CE5EBEEE8FDB2172F477DF4900D310536C0", Utils.bytesToHex(sig.encode()).toUpperCase(Locale.ROOT));
    }

    @Test
    public void signTaprootKeypath() {
        Transaction tx = new Transaction(Utils.hexToBytes("02000000000101786ed355f998b98f8ef8ef2acf461577325cf170a9133d48a17aba957eb97ff00000000000ffffffff0100e1f50500000000220020693a94699e6e41ab302fd623a9bf5a5b2d6606cbfb35c550d1cb4300451356a102473044022004cc317c20eb9e372cb0e640f51eb2b8311616125321b11dbaa5671db5a3ca2a02207ae3d2771b565be98ae56e21045b9629c94b6ca8f4e3932260e54d4f0e2016b30121032da1692a41a61ad14f3795b31d33431abf8d6ee161b997d004c26a37bc20083500000000"));
        Transaction spendingTx = new Transaction(Utils.hexToBytes("01000000011af4dca4a6bc6da092edca5390355891da9bbe76d2be1c04d067ec9c3a3d22b10000000000000000000180f0fa0200000000160014a3bcb5f272025cc66dc42e7518a5846bd60a9c9600000000"));

        Sha256Hash hash = spendingTx.hashForTaprootSignature(tx.getOutputs(), 0, false, null, SigHash.DEFAULT, null);
        ECKey privateKey = ECKey.fromPrivate(Utils.hexToBytes("d9bc817b92916a24b87d25dc48ef466b4fcd6c89cf90afbc17cba40eb8b91330"));
        SchnorrSignature sig = privateKey.signSchnorr(hash);

        Assertions.assertEquals("7b04f59bc8f5c2c33c9b8acbf94743de74cc25a6052b52ff61a516f7c5ca19cc68345ba99b354f22bfaf5c04de395b9223f3bf0a5c351fc1cc68c224f4e5b202", Utils.bytesToHex(sig.encode()));

        ECKey pubKey = ECKey.fromPublicOnly(privateKey);
        Assertions.assertTrue(pubKey.verify(hash, new TransactionSignature(sig, SigHash.DEFAULT)));
    }
}
