package com.sparrowwallet.drongo.crypto;

import com.sparrowwallet.drongo.protocol.Base58;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.UnsupportedEncodingException;
import java.security.GeneralSecurityException;
import java.util.Arrays;

public class BIP38Test {
    @Test
    public void testNoCompressionNoEC() throws GeneralSecurityException, UnsupportedEncodingException {
        Assertions.assertEquals("5KN7MzqK5wt2TP1fQCYyHBtDrXdJuXbUzm4A9rKAteGu3PvKFYq", BIP38.decrypt("TestingOneTwoThree", "6PRNF91EqhBTVq9WauycyVMEGKQusX5qKmL52mHtTe1HB6VDiXJ3yydG63").toString());
        Assertions.assertEquals("5HtasZ6ofTHP6HCwTqTkLDuLQisYPah7aUnSKfC7h4hMUWCFQCv", BIP38.decrypt("Satoshi", "6PRQpo91Tb6yMVLSNuEffjytSc5ChKXKQGms5tVduzCV82Cbb9YFckfkS4").toString());
    }

    @Test
    public void testCompressionNoEC() throws GeneralSecurityException, UnsupportedEncodingException {
        Assertions.assertEquals("L44B5gGEpqEDRS9vVPz7QT35jcBG2r3CZwSwQ4fCewXAhAfxXxw3", BIP38.decrypt("TestingOneTwoThree", "6PYXWyPGrGANbiUarav2e8RWZqqmVDmAPNijNgCVcmsaCwiTXeUkLEonfS").toString());
        Assertions.assertEquals("KwYgW8gcxj1JWJXhPSu4Fqwzfhp5Yfi42mdYmMa4XqK7NJzyqp9X", BIP38.decrypt("Satoshi", "6PYRj4abdJbb39UQQPs8KFMa5AwsHVvJwDtMTgEMNoZ6Hek3sFR3RuSuQW").toString());
    }

    @Test
    public void testCompressionEC() throws GeneralSecurityException, UnsupportedEncodingException {
        Assertions.assertEquals("5Hu6pn5LAGxYNmgNa8RJHkTnrrf1JBqCLPhR7mZF3E4rEs4Zp4w", BIP38.decrypt("TestingOneTwoThree", "6PfSbXmUE6BgSWWU8WuTL5BbzzN5eV6WrPXCKqbqmV5wg1nuVzua2z9RLY").toString());
        Assertions.assertEquals("5JTPaqDnBPT6WGNDYZb3gJxTYJffGPALZeiCcVkmA3Jnuovf3GW", BIP38.decrypt("Satoshi", "6PfPxbQtYqQXuUGpf3sSTFw9QaJ3pybcDqSeqV3TX4wM2i9W6ieg6B6LXm").toString());
    }

    @Test
    public void testCompressionECLot() throws GeneralSecurityException, UnsupportedEncodingException {
        Assertions.assertEquals("5JRmGuZudus4XY4uNrMNHE2bxFeVUDxoDUpSLw4wMp5bM3RpHwz", BIP38.decrypt("MOLON LABE", "6PgMYaq5oxRxu9FVJmrF6mbfQwJeFBbEeoLLEp1vfmQQEkXFt1itFUBAqw").toString());
        Assertions.assertEquals("5JEqnCsqi1AV5VEkfnkBY7RvpuRNfhMTtExik2t39amxgh35niS", BIP38.decrypt("\u039C\u039F\u039B\u03A9\u039D \u039B\u0391\u0392\u0395", "6PgEidsbnwDCDnCfdHsY1nMw1zJMi1NfC9wh1sKojEaygDtEWiBcaDNLqh").toString());
    }

    @Test
    public void testCompressionFlagEC() throws GeneralSecurityException, UnsupportedEncodingException {
        Assertions.assertEquals("5KVm2sYT9xpdLEKkBM3XMTWtgsgdxS6kvHqnGfGM8mMUakfpivf", BIP38.decrypt("TestingOneTwoThree", "6PfRhqbH9jGVJqQ67c35EERqZUiY1TsQTRbZzfZHxqxybAatKQsdRxF3ZQ").toString());
        Assertions.assertEquals("L4dwMG5pSZPDMsojafU8yJ2w8zhx7fnQrDLJp7tjsGmNjcDPWPWP", BIP38.decrypt("TestingOneTwoThree", "6PnTgQNarh8JgTAueQpRjYfbP5jF1CB411aaznqKVSUb2tVq1G23P5Z9r9").toString());
    }

    @Test
    public void testIncorrectPassphrase() {
        Assertions.assertThrows(InvalidPasswordException.class, () -> BIP38.decrypt("TestingOneTwoThreeFour", "6PRNF91EqhBTVq9WauycyVMEGKQusX5qKmL52mHtTe1HB6VDiXJ3yydG63"));
        Assertions.assertThrows(InvalidPasswordException.class, () -> BIP38.decrypt("TestingOneTwoThreeFour", "6PYXWyPGrGANbiUarav2e8RWZqqmVDmAPNijNgCVcmsaCwiTXeUkLEonfS"));
        Assertions.assertThrows(InvalidPasswordException.class, () -> BIP38.decrypt("TestingOneTwoThreeFour", "6PfSbXmUE6BgSWWU8WuTL5BbzzN5eV6WrPXCKqbqmV5wg1nuVzua2z9RLY"));
        Assertions.assertThrows(InvalidPasswordException.class, () -> BIP38.decrypt("MOLON LABE!", "6PgMYaq5oxRxu9FVJmrF6mbfQwJeFBbEeoLLEp1vfmQQEkXFt1itFUBAqw"));
    }

    @Test
    public void testMalformedKey() {
        byte[] valid = Base58.decodeChecked("6PRNF91EqhBTVq9WauycyVMEGKQusX5qKmL52mHtTe1HB6VDiXJ3yydG63");
        byte[] truncated = Arrays.copyOfRange(valid, 0, valid.length - 1);
        byte[] unknownType = Arrays.copyOf(valid, valid.length);
        unknownType[1] = 0x44;

        Assertions.assertThrows(GeneralSecurityException.class, () -> BIP38.decrypt("TestingOneTwoThree", Base58.encodeChecked(truncated)));
        Assertions.assertThrows(GeneralSecurityException.class, () -> BIP38.decrypt("TestingOneTwoThree", Base58.encodeChecked(unknownType)));
        Assertions.assertThrows(GeneralSecurityException.class, () -> BIP38.decryptNoEC("TestingOneTwoThree", truncated));
        Assertions.assertThrows(GeneralSecurityException.class, () -> BIP38.decryptEC("TestingOneTwoThree", truncated));
    }
}
