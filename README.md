# tap-to-pay-emv

A small Java toolkit for reading what a contactless card and a payment terminal say to each other,
and for checking the cryptogram the card produces the same way the issuer would.

I've worked on the authorisation side of card payments for a while, where the chip data shows up
as an opaque blob in field 55 and the ARQC check is something the HSM does for you. I wanted to go
one level down and actually follow a tap from SELECT to GENERATE AC, byte by byte, and recompute
the cryptogram myself. This is the result. It is a learning tool, not a kernel.

## What a tap looks like

```
 Terminal                                                    Card
    |                                                          |
    |-- SELECT 2PAY.SYS.DDF01 (PPSE) ------------------------->|
    |<------------------------- FCI: list of AIDs + priority --|
    |-- SELECT AID A0000000031010 ---------------------------->|
    |<----------------------------------- FCI: label, PDOL ----|
    |-- GET PROCESSING OPTIONS (PDOL data: TTQ, amount, UN) -->|
    |<------------------------------------------ AIP, AFL -----|
    |-- READ RECORD (for every record in the AFL) ------------>|
    |<------------- track 2, PAN, PSN, expiry, CDOL1, ... -----|
    |-- GENERATE AC, ask for ARQC (CDOL1 data) --------------->|
    |<------------------------------- CID, ATC, AC, IAD -------|
    |                                                          |
    |== authorisation request to issuer (ARQC in DE 55) ==>  Issuer: derive keys,
    |<== response with ARC + ARPC =========================  check ARQC, make ARPC
```

The interesting part is the last two steps. The card holds a master key MK derived from the
issuer's IMK and its own PAN/PSN. For each transaction it derives a session key from the ATC
and MACs the transaction data the terminal gave it (via CDOL1) plus its own AIP and ATC.
The issuer repeats the derivation, recomputes the MAC and compares it with tag 9F26. If it
matches, it sends back an ARPC so the card can tell the response really came from its issuer.

## What's in here

- `tlv` - BER-TLV parser and encoder (1-3 byte tags, constructed vs primitive, long form
  lengths 81/82/83, 00 padding), a tag dictionary for the ~70 tags you actually meet and a tree printer.
  `Dol` handles PDOL/CDOL1: build the data from values, or split command data back into named values.
- `apdu` - command/response APDUs (SELECT, GPO, READ RECORD, GENERATE AC) and status word decoding.
- `decode` - AIP, AFL, Track 2 equivalent, CID, TVR.
- `crypto` - EMV Option A master key derivation, common session key derivation, ISO 9797-1
  MAC algorithm 3 (retail MAC) with padding method 2, ARPC method 1. AES session key + CMAC as well.
- `transcript` - loads a transcript (JSON or a plain `>`/`<` text log), replays it and explains each step,
  and runs the issuer side ARQC check on it.

No dependencies besides Jackson for the JSON transcripts. Crypto is plain JCE (`DESede`, `DES`, `AES`);
AES-CMAC is hand written since the JDK has none (tested against the RFC 4493 vectors).

## Quickstart

Needs Java 17 and Maven.

```
make test            # or: mvn verify
make build           # target/emv.jar, a fat jar

java -jar target/emv.jar dump examples/online-arqc.json
java -jar target/emv.jar arqc examples/online-arqc.json --imk 0123456789ABCDEFFEDCBA9876543210
java -jar target/emv.jar tlv 770E8202198094080801010010010101
```

`arqc` exits 0 when the cryptogram matches and 3 when it doesn't, so it can be scripted.
Options: `--iad` appends the whole 9F10 to the MAC input, `--arc` sets the response code for
the ARPC (default `3030`), `--aes-mk` switches to AES with a given ICC master key.

## Example output

Steps 3, 4 and 6 of the sample transcript:

```
$ java -jar target/emv.jar dump examples/online-arqc.json
...
[3] GET PROCESSING OPTIONS
  C-APDU 80A80000128310360000000000000015009BADBCAB084000
    PDOL data:
      9F66 Terminal Transaction Qualifiers (TTQ) = 36000000
      9F02 Amount, Authorised (Numeric) = 000000001500
      9F37 Unpredictable Number = 9BADBCAB
      5F2A Transaction Currency Code = 0840
  R-APDU SW 9000 OK
    77 Response Message Template Format 2
       82 Application Interchange Profile (AIP) [2] 1980
       94 Application File Locator (AFL) [8] 0801010010010101
    -> AIP 1980 [cardholder verification, terminal risk management, CDA, EMV mode]
    -> AFL SFI 1, record 1
    -> AFL SFI 2, record 1 (1 for ODA)

[4] READ RECORD SFI 1 #1
  C-APDU 00B2010C00
    SFI 1 record 1
  R-APDU SW 9000 OK
    70 READ RECORD Response Message Template
       57 Track 2 Equivalent Data [19] 4761739001010010D25122010000012345678F
       5F20 Cardholder Name [9] 544553542F43415244  "TEST/CARD"
    -> track 2: PAN 476173******0010, exp 2512, service code 201 (chip), discretionary 0000012345678

[6] GENERATE AC (ARQC)
  C-APDU 80AE80001D000000001500000000000000084000000000000840231128009BADBCAB00
    terminal asks for ARQC (go online)
    CDOL1 data:
      9F02 Amount, Authorised (Numeric) = 000000001500
      9F03 Amount, Other (Numeric) = 000000000000
      9F1A Terminal Country Code = 0840
      95 Terminal Verification Results (TVR) = 0000000000 (no bits set)
      5F2A Transaction Currency Code = 0840
      9A Transaction Date = 231128
      9C Transaction Type = 00
      9F37 Unpredictable Number = 9BADBCAB
  R-APDU SW 9000 OK
    77 Response Message Template Format 2
       9F27 Cryptogram Information Data (CID) [1] 80
       9F36 Application Transaction Counter (ATC) [2] 001C
       9F26 Application Cryptogram [8] 387242FB57E15B83
       9F10 Issuer Application Data (IAD) [7] 06010A03A0A000
    -> CID ARQC (go online)
    -> ATC 001C
    -> AC  387242FB57E15B83
    -> IAD 06010A03A0A000
```

And the issuer side check:

```
$ java -jar target/emv.jar arqc examples/online-arqc.json --imk 0123456789ABCDEFFEDCBA9876543210
PAN / PSN       4761739001010010 / 01
ATC             001C
ICC master key  2F02C8B0E9CBC7B05B5167F7A1CDE6E5
session key     0FF7B849D05954D7F561EC09B88A2E01
MAC input       000000001500000000000000084000000000000840231128009BADBCAB1980001C
ARQC (card)     387242FB57E15B83
ARQC (computed) 387242FB57E15B83
ARQC OK
ARPC (ARC 3030) 671D4F0BDE3261EC
```

## Transcripts

Everything in `examples/` and `src/test/resources/transcripts` is synthetic. The card is the
well known test PAN 4761739001010010, PSN 01, and the keys are the usual test keys
(`0123456789ABCDEFFEDCBA9876543210` as IMK, `00112233445566778899AABBCCDDEEFF` for AES).
I built the responses by hand and computed the cryptograms with a separate throwaway script (openssl) to have
vectors that don't come from the code under test.

JSON:

```json
{
  "description": "...",
  "steps": [
    { "label": "SELECT PPSE", "command": "00A404000E325041592E5359532E444446303100", "response": "6F30...9000" }
  ]
}
```

Text (what you get if you copy a reader log and tidy it a bit):

```
# description
## SELECT PPSE
> 00A404000E325041592E5359532E444446303100
< 6F30840E325041592E5359532E4444463031A51EBF0C1B61194F07A0000000031010500B54455354204352454449548701019000
```

## Design notes

- The parser keeps the raw value of constructed nodes next to the children. It costs some memory
  and buys an exact round trip and easy access to the bytes that go into a MAC.
- `KernelData` is a flat tag -> value map filled while replaying. Real kernels care about which
  template a tag came from; for a dump tool "last one wins" is good enough and keeps it simple.
- What goes into the AC besides CDOL1 data + AIP + ATC depends on the scheme's cryptogram
  version (whole IAD, only the CVR, padding method 1 vs 2...). I implemented the EMV common
  session key flavour and made IAD an option instead of pretending to support every CVN.

## Limitations / next

- No scheme specific cryptogram versions (Visa CVN 10/18/22, M/Chip CVN 16/17 etc.), only the
  generic EMV Book 2 variant.
- No offline data authentication (SDA/DDA/CDA certificate chain recovery). Probably the next thing.
- AES only from an ICC master key; the AES IMK -> MK derivation (Option C) is not done.
- GENERATE AC with CDA (response signed with the ICC key) is parsed but not verified.
- Reading a real card over PC/SC (`javax.smartcardio`) would be fun and would make the
  transcripts real instead of hand built.

## License

MIT
