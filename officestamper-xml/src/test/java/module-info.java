/// Test suite for the makeshift raw-XML provider module.
///
/// Validates that the decoupled engine + provider SPI suffices to stamp documents by
/// manipulating the OOXML XML directly, without docx4j.
module pro.verron.officestamper.xml.test {
    requires pro.verron.officestamper;
    requires pro.verron.officestamper.xml;

    requires org.junit.jupiter.api;

    opens pro.verron.officestamper.xml.test;
    exports pro.verron.officestamper.xml.test;
}
