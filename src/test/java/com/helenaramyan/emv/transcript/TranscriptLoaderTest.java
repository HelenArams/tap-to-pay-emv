package com.helenaramyan.emv.transcript;

import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TranscriptLoaderTest {

    static Path resource(String name) throws URISyntaxException {
        return Path.of(TranscriptLoaderTest.class.getResource("/transcripts/" + name).toURI());
    }

    @Test
    void loadsJson() throws Exception {
        Transcript t = TranscriptLoader.load(resource("online-arqc.json"));
        assertThat(t.description()).startsWith("Synthetic online purchase");
        assertThat(t.steps()).extracting(Step::label).containsExactly(
                "SELECT PPSE", "SELECT AID", "GET PROCESSING OPTIONS",
                "READ RECORD SFI 1 #1", "READ RECORD SFI 2 #1", "GENERATE AC (ARQC)");
        assertThat(t.steps()).allMatch(s -> s.response().isSuccess());
    }

    @Test
    void jsonAndTextVersionsAreTheSame() throws Exception {
        Transcript json = TranscriptLoader.load(resource("online-arqc.json"));
        Transcript text = TranscriptLoader.load(resource("online-arqc.txt"));
        assertThat(text.steps()).hasSameSizeAs(json.steps());
        for (int i = 0; i < json.steps().size(); i++) {
            assertThat(text.steps().get(i).command().toHex()).isEqualTo(json.steps().get(i).command().toHex());
            assertThat(text.steps().get(i).response().toString()).isEqualTo(json.steps().get(i).response().toString());
            assertThat(text.steps().get(i).label()).isEqualTo(json.steps().get(i).label());
        }
    }

    @Test
    void textWithoutLabelsUsesCommandName() {
        Transcript t = TranscriptLoader.fromText("""
                # just a ppse
                > 00A404000E325041592E5359532E444446303100
                < 6A82
                """);
        assertThat(t.description()).isEqualTo("just a ppse");
        assertThat(t.steps()).singleElement().satisfies(s -> {
            assertThat(s.label()).isEqualTo("SELECT");
            assertThat(s.response().sw()).isEqualTo(0x6A82);
        });
    }

    @Test
    void textRejectsDanglingCommand() {
        assertThatThrownBy(() -> TranscriptLoader.fromText("> 00B2011400\n"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no response");
        assertThatThrownBy(() -> TranscriptLoader.fromText("< 9000\n"))
                .hasMessageContaining("line 1");
    }

    @Test
    void jsonNeedsSteps() {
        assertThatThrownBy(() -> TranscriptLoader.fromJson("{\"description\": \"x\"}"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
