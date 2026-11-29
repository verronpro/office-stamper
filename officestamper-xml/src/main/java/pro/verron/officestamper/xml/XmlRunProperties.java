package pro.verron.officestamper.xml;

import pro.verron.officestamper.api.RunProperties;

/// Raw-XML implementation of [RunProperties]: snapshots a run's `w:rPr` element.
record XmlRunProperties(org.w3c.dom.Element rPr) implements RunProperties {

    @Override
    public <T> T unwrap(Class<T> type) {
        if (type.isInstance(rPr)) return type.cast(rPr);
        throw new IllegalArgumentException("Cannot unwrap RunProperties as " + type.getName());
    }
}
