package pro.verron.officestamper.docx4j11.test;

import org.docx4j.openpackaging.packages.OpcPackage;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pro.verron.officestamper.docx.openpackaging.OpenPackage;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class OpenPackageTest {

    private static Map<OpcPackage, Map<?, ?>> pool() throws ReflectiveOperationException {
        Field field = OpenPackage.class.getDeclaredField("pool");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<OpcPackage, Map<?, ?>> pool = (Map<OpcPackage, Map<?, ?>>) field.get(null);
        return pool;
    }

    private static int poolSize() throws ReflectiveOperationException {
        return pool().size();
    }

    @BeforeEach
    void startWithAnEmptyPool() throws ReflectiveOperationException {
        // The pool is static. A previous test's document can still be listed
        // in it while its WeakHashMap entry awaits asynchronous expunging, so
        // a measured baseline would depend on GC timing. Start from a known
        // empty pool instead.
        pool().clear();
    }

    private static void awaitCollection(WeakReference<?> reference,
                                        int expectedPoolSize)
            throws ReflectiveOperationException {
        // Clearing a WeakReference is one thing; the JVM reference-handler
        // thread enqueues it into the pool's WeakHashMap queue ASYNCHRONOUSLY
        // afterwards, and WeakHashMap only expunges stale entries on access.
        // A bounded number of full-GC passes (each System.gc() is a
        // synchronous full GC on HotSpot) gives that handoff time to complete.
        for (var i = 0;
             i < 50 && (reference.get() != null
                        || poolSize() != expectedPoolSize);
             i++) {
            System.gc();
        }
        assertNull(reference.get(), "the document was not collectable");
        assertEquals(expectedPoolSize, poolSize(),
                     "the pool must not retain dropped documents");
    }

    @Test
    @DisplayName("getOrCreate caches the OpenPackage per document and part")
    void cachesPerDocumentAndPart() throws Exception {
        var document = WordprocessingMLPackage.createPackage();
        var part = document.getMainDocumentPart();
        var openPackage = OpenPackage.getOrCreate(document, part);
        assertSame(openPackage, OpenPackage.getOrCreate(document, part));
    }

    @Test
    @DisplayName("A document no longer referenced by the caller leaves the pool (#808)")
    void droppedDocumentsLeaveThePool() throws Exception {
        var baseline = poolSize();
        var document = WordprocessingMLPackage.createPackage();
        OpenPackage.getOrCreate(document, document.getMainDocumentPart());
        var reference = new WeakReference<>(document);
        assertEquals(baseline + 1, poolSize(), "the stamped document should be pooled");
        // The local slot must be cleared explicitly: the JVM may keep locals
        // strongly reachable past their scope, which would defeat the test.
        document = null;
        awaitCollection(reference, baseline);
    }
}
