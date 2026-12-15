package lang.ktav;

import lang.ktav.internal.WireJson;
import lang.ktav.pure.PureKtav;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

final class Portable09Test {
    private static String str(Value v) {
        return ((Value.Str) v).value();
    }

    @Test void portable() throws IOException {
        String file = System.getenv("KTAV_PORTABLE");
        if (file == null) return; // Generated in the no-native job.
        var rows = ((Value.Arr) WireJson.decode(Files.readAllBytes(Path.of(file)))).items();
        assertEquals(1577, rows.size());
        assertAll(IntStream.range(0, rows.size()).mapToObj(i -> (Executable) () -> {
            var row = ((Value.Arr) rows.get(i)).items();
            try {
                run(row);
            } catch (RuntimeException | AssertionError ex) {
                throw new AssertionError("case " + i + ": " + ex + " " + row, ex);
            }
        }));
    }

    private static void run(List<Value> row) {
        String op = str(row.get(0)), src = str(row.get(1)), path = str(row.get(2));
        Value arg = op.equals("utf8") ? row.get(3) : WireJson.decode(str(row.get(3)).getBytes(UTF_8));
        String want = str(row.get(4));
        var keys = ((Value.Arr) row.get(5)).items().stream().map(Portable09Test::str).toList();
        switch (op) {
            case "edit" -> {
                assertEquals(want, PureKtav.editValue(src, path, arg));
                assertEquals(want, PureKtav.editValueSegments(src, keys, arg));
            }
            case "insert" -> {
                assertEquals(want, PureKtav.insertValue(src, path, arg));
                assertEquals(want, PureKtav.insertValueSegments(src, keys, arg));
            }
            case "remove" -> {
                assertEquals(want, PureKtav.removeValue(src, path));
                assertEquals(want, PureKtav.removeValue(src.getBytes(UTF_8), path));
                assertEquals(want, PureKtav.removeValueSegments(src.getBytes(UTF_8), keys));
                assertEquals(want, PureKtav.removeValueSegments(src, keys));
            }
            case "rename" -> {
                assertEquals(want, PureKtav.renameKey(src, path, str(arg)));
                assertEquals(want, PureKtav.renameKeySegments(src, keys, str(arg)));
            }
            case "transition", "expand" -> {
                String got = PureKtav.editValue(src, path, arg);
                assertEquals(PureKtav.loads(want), PureKtav.loads(got));
                if (op.equals("expand")) assertTrue(got.contains("cfg: {\n"));
                else {
                    assertTrue(got.startsWith(keys.get(0)) && got.endsWith(keys.get(1)));
                    if (src.equals(want)) assertEquals(src, got);
                }
            }
            case "unsupported" -> assertEquals("EditUnsupported", assertThrows(KtavException.class,
                    () -> PureKtav.editValue(src, path, arg)).getError());
            case "escape" -> {
                var err = assertThrows(KtavException.class, () -> PureKtav.loads(src));
                assertEquals("BadEscapeSequence", err.getError());
                assertEquals(Long.valueOf(path), err.getSpanStart());
                assertEquals(Long.valueOf(want), err.getSpanEnd());
            }
            case "writer" -> {
                var err = assertThrows(KtavException.class, () -> PureKtav.dumps(arg));
                assertEquals(path, err.getReason());
                assertEquals(keys, err.getPath());
            }
            case "format" -> assertEquals(want, PureKtav.format(src));
            case "trivia" -> assertEquals(Boolean.parseBoolean(want),
                    !PureKtav.format(src).equals(PureKtav.canonicalFromSource(src)));
            case "utf8" -> {
                String[] octets = str(row.get(3)).replace("[", "").replace("]", "").split(",");
                byte[] input = new byte[octets.length];
                for (int i = 0; i < input.length; i++) input[i] = (byte) Integer.parseInt(octets[i]);
                assertEquals("InvalidUtf8", assertThrows(KtavException.class,
                        () -> PureKtav.loads(input)).getError());
            }
            case "invalid" -> assertThrows(KtavException.class, () -> PureKtav.loads(src));
            case "value" -> assertArrayEquals(WireJson.encode(arg), WireJson.encode(PureKtav.loads(src)));
            case "roundtrip", "document" -> {
                var value = op.equals("document") ? PureKtav.loads(src) : arg;
                assertEquals(value, PureKtav.loads(PureKtav.dumps(value)));
            }
            default -> fail(op);
        }
    }
}
