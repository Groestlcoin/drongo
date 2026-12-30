package com.sparrowwallet.drongo.dns;

import com.sparrowwallet.drongo.address.Address;
import com.sparrowwallet.drongo.silentpayments.SilentPayment;
import com.sparrowwallet.drongo.silentpayments.SilentPaymentAddress;
import com.sparrowwallet.drongo.uri.BitcoinURI;
import com.sparrowwallet.drongo.wallet.Payment;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class DnsPaymentCacheTest {
    @Test
    public void paymentLookupMatchesRecipient() throws Exception {
        Address paid = Address.fromString("grs1qwthe43xeuasklclq4kvhreluv3hu92rzyrftt3");
        Address other = Address.fromString("grs1qztwy6xen3zdtt7z0vrgapmjtfz8acjkfu94q87");

        DnsPayment otherPayment = new DnsPayment("other@example.com", new BitcoinURI("groestlcoin:" + other), new byte[0]);
        DnsPaymentCache.putDnsPayment(paid, otherPayment);
        Assertions.assertNull(DnsPaymentCache.getDnsPayment(new Payment(paid, "label", 1000, false)));

        DnsPayment paidPayment = new DnsPayment("paid@example.com", new BitcoinURI("groestlcoin:" + paid), new byte[0]);
        DnsPaymentCache.putDnsPayment(paid, paidPayment);
        Assertions.assertEquals(paidPayment, DnsPaymentCache.getDnsPayment(new Payment(paid, "label", 1000, false)));
    }

    @Test
    public void silentPaymentLookupMatchesRecipient() throws Exception {
        SilentPaymentAddress paid = SilentPaymentAddress.from("grssp1qqgste7k9hx0qftg6qmwlkqtwuy6cycyavzmzj85c6qdfhjdpdjtdgqjuexzk6murw56suy3e0rd2cgqvycxttddwsvgxe2usfpxumr70xcyzlle9");
        SilentPaymentAddress other = SilentPaymentAddress.from("grssp1qqgrz6j0lcqnc04vxccydl0kpsj4frfje0ktmgcl2t346hkw30226xqupawdf48k8882j0strrvcmgg2kdawz53a54dd376ngdhak364hzc686lu6");

        DnsPayment otherPayment = new DnsPayment("other@example.com", new BitcoinURI("groestlcoin:?" + BitcoinURI.FIELD_SILENT_PAYMENTS_ADDRESS + "=" + other.getAddress()), new byte[0]);
        DnsPaymentCache.putDnsPayment(paid, otherPayment);
        Assertions.assertNull(DnsPaymentCache.getDnsPayment(new SilentPayment(paid, "label", 1000, false)));

        DnsPayment paidPayment = new DnsPayment("paid@example.com", new BitcoinURI("groestlcoin:?" + BitcoinURI.FIELD_SILENT_PAYMENTS_ADDRESS + "=" + paid.getAddress()), new byte[0]);
        DnsPaymentCache.putDnsPayment(paid, paidPayment);
        Assertions.assertEquals(paidPayment, DnsPaymentCache.getDnsPayment(new SilentPayment(paid, "label", 1000, false)));
    }
}

