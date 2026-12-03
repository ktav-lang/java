package consumer;

import lang.ktav.Ktav;
import lang.ktav.Value;

/**
 * End-to-end run of the INSTALLED package (resolved from mavenLocal,
 * zero repo classpath): parse, edit, and round-trip a document, and
 * report the loaded library version. Confirms the host consumer gets
 * the working 0.9.0 candidate — not a stale 0.8.1 artifact.
 */
public final class Smoke {

    public static void main(String[] args) {
        String source = "service: web\nport: 8080\n";
        Value parsed = Ktav.loads(source);
        if (parsed == null) {
            throw new AssertionError("installed package failed to parse");
        }
        String edited = Ktav.editValue(source, "port", new Value.Int("9090"));
        if (!"service: web\nport: 9090\n".equals(edited)) {
            throw new AssertionError("unexpected edit result: " + edited);
        }
        String roundTrip = Ktav.dumps(Ktav.loads(edited));
        if (!edited.equals(roundTrip)) {
            throw new AssertionError("round-trip mismatch: " + roundTrip);
        }
        System.out.println("installed ktav package works; native version: "
                + Ktav.nativeVersion());
    }
}
