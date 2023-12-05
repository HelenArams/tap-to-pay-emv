package com.helenaramyan.emv.tlv;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Names and value formats for the tags you actually meet in a contactless flow.
 * Not complete by any means - EMV Book 3 Annex A plus a few kernel specific ones.
 */
public final class TagDictionary {

    public enum Format {
        /** b - raw bytes, show as hex */
        BINARY,
        /** n - BCD numeric, right justified, leading zeros */
        NUMERIC,
        /** cn - compressed numeric, left justified, F padded */
        COMPRESSED_NUMERIC,
        /** an / ans - printable text */
        TEXT,
        /** a Data Object List (tag + length pairs, no values) */
        DOL,
        TEMPLATE
    }

    public record TagInfo(String name, Format format) {
    }

    private static final Map<Tag, TagInfo> TAGS = new HashMap<>();

    static {
        // templates
        t("6F", "File Control Information (FCI) Template", Format.TEMPLATE);
        t("A5", "FCI Proprietary Template", Format.TEMPLATE);
        t("BF0C", "FCI Issuer Discretionary Data", Format.TEMPLATE);
        t("61", "Application Template", Format.TEMPLATE);
        t("70", "READ RECORD Response Message Template", Format.TEMPLATE);
        t("77", "Response Message Template Format 2", Format.TEMPLATE);
        t("83", "Command Template", Format.BINARY);
        t("80", "Response Message Template Format 1", Format.BINARY);

        // selection
        t("84", "Dedicated File (DF) Name", Format.BINARY);
        t("4F", "Application Identifier (AID)", Format.BINARY);
        t("50", "Application Label", Format.TEXT);
        t("87", "Application Priority Indicator", Format.BINARY);
        t("9F12", "Application Preferred Name", Format.TEXT);
        t("5F2D", "Language Preference", Format.TEXT);
        t("9F38", "Processing Options Data Object List (PDOL)", Format.DOL);
        t("9F11", "Issuer Code Table Index", Format.NUMERIC);
        t("9F0A", "Application Selection Registered Proprietary Data", Format.BINARY);

        // GPO
        t("82", "Application Interchange Profile (AIP)", Format.BINARY);
        t("94", "Application File Locator (AFL)", Format.BINARY);

        // card data
        t("57", "Track 2 Equivalent Data", Format.BINARY);
        t("5A", "Application PAN", Format.COMPRESSED_NUMERIC);
        t("5F20", "Cardholder Name", Format.TEXT);
        t("5F24", "Application Expiration Date", Format.NUMERIC);
        t("5F25", "Application Effective Date", Format.NUMERIC);
        t("5F28", "Issuer Country Code", Format.NUMERIC);
        t("5F30", "Service Code", Format.NUMERIC);
        t("5F34", "PAN Sequence Number (PSN)", Format.NUMERIC);
        t("9F07", "Application Usage Control", Format.BINARY);
        t("9F08", "Application Version Number (card)", Format.BINARY);
        t("8C", "Card Risk Management DOL 1 (CDOL1)", Format.DOL);
        t("8D", "Card Risk Management DOL 2 (CDOL2)", Format.DOL);
        t("8E", "Cardholder Verification Method (CVM) List", Format.BINARY);
        t("8F", "Certification Authority Public Key Index", Format.BINARY);
        t("90", "Issuer Public Key Certificate", Format.BINARY);
        t("92", "Issuer Public Key Remainder", Format.BINARY);
        t("9F32", "Issuer Public Key Exponent", Format.BINARY);
        t("9F46", "ICC Public Key Certificate", Format.BINARY);
        t("9F47", "ICC Public Key Exponent", Format.BINARY);
        t("9F48", "ICC Public Key Remainder", Format.BINARY);
        t("9F49", "Dynamic Data Authentication DOL (DDOL)", Format.DOL);
        t("9F4A", "Static Data Authentication Tag List", Format.BINARY);
        t("9F0D", "Issuer Action Code - Default", Format.BINARY);
        t("9F0E", "Issuer Action Code - Denial", Format.BINARY);
        t("9F0F", "Issuer Action Code - Online", Format.BINARY);
        t("9F42", "Application Currency Code", Format.NUMERIC);
        t("9F44", "Application Currency Exponent", Format.NUMERIC);

        // terminal / transaction
        t("9F02", "Amount, Authorised (Numeric)", Format.NUMERIC);
        t("9F03", "Amount, Other (Numeric)", Format.NUMERIC);
        t("9F1A", "Terminal Country Code", Format.NUMERIC);
        t("95", "Terminal Verification Results (TVR)", Format.BINARY);
        t("5F2A", "Transaction Currency Code", Format.NUMERIC);
        t("9A", "Transaction Date", Format.NUMERIC);
        t("9C", "Transaction Type", Format.NUMERIC);
        t("9F21", "Transaction Time", Format.NUMERIC);
        t("9F37", "Unpredictable Number", Format.BINARY);
        t("9F35", "Terminal Type", Format.NUMERIC);
        t("9F33", "Terminal Capabilities", Format.BINARY);
        t("9F40", "Additional Terminal Capabilities", Format.BINARY);
        t("9F34", "Cardholder Verification Method (CVM) Results", Format.BINARY);
        t("9F66", "Terminal Transaction Qualifiers (TTQ)", Format.BINARY);
        t("9F6E", "Form Factor Indicator / Third Party Data", Format.BINARY);
        t("9F4E", "Merchant Name and Location", Format.TEXT);

        // cryptogram
        t("9F26", "Application Cryptogram", Format.BINARY);
        t("9F27", "Cryptogram Information Data (CID)", Format.BINARY);
        t("9F36", "Application Transaction Counter (ATC)", Format.BINARY);
        t("9F10", "Issuer Application Data (IAD)", Format.BINARY);
        t("9F4B", "Signed Dynamic Application Data", Format.BINARY);
        t("9F6C", "Card Transaction Qualifiers (CTQ)", Format.BINARY);
        t("91", "Issuer Authentication Data", Format.BINARY);
        t("8A", "Authorisation Response Code", Format.TEXT);
    }

    private static void t(String hex, String name, Format format) {
        TAGS.put(Tag.of(hex), new TagInfo(name, format));
    }

    private TagDictionary() {
    }

    public static Optional<TagInfo> lookup(Tag tag) {
        return Optional.ofNullable(TAGS.get(tag));
    }

    public static String name(Tag tag) {
        return lookup(tag).map(TagInfo::name).orElse("Unknown");
    }
}
