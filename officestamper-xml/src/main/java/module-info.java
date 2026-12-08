/// Makeshift docx4j-free provider for the OfficeStamper API seam: implements the provider SPI
/// by manipulating the OOXML XML directly with org.w3c.dom, with no docx4j dependency. Exists
/// to validate that the decoupled engine + provider SPI is sufficient to stamp documents
/// without docx4j; deliberately narrow (body paragraphs, runs, inline smart tags, anchored
/// comments). Not production-ready.
module pro.verron.officestamper.xml {
    requires java.xml;
    requires pro.verron.officestamper;
    requires org.jspecify;

    exports pro.verron.officestamper.xml;
    exports pro.verron.officestamper.xml.preset;

    provides pro.verron.officestamper.api.OfficeStamper with pro.verron.officestamper.xml.XmlStamperProvider;
}
