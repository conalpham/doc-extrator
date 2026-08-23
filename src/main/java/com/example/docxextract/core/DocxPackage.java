package com.example.docxextract.core;

import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Doc/ghi mot file .docx o muc zip entry.
 *
 * <p><b>Nguyen tac giu format:</b> moi part duoc giu nguyen byte goc. Chi nhung part
 * duoc goi {@link #putXml} moi bi serialize lai. Nho vay styles.xml, theme1.xml,
 * fontTable.xml, settings.xml, media/... di ra y het luc di vao - khong co bat ky
 * buoc chuyen doi nao lam mat thuoc tinh format.
 */
public class DocxPackage {

    /** Giu nguyen thu tu entry trong zip goc. */
    private final Map<String, byte[]> parts = new LinkedHashMap<>();
    private final Map<String, Document> parsed = new HashMap<>();
    private final Set<String> dirty = new java.util.HashSet<>();

    private DocxPackage() {
    }

    public static DocxPackage read(InputStream in) throws IOException {
        DocxPackage pkg = new DocxPackage();
        try (ZipInputStream zin = new ZipInputStream(in)) {
            ZipEntry e;
            byte[] buf = new byte[8192];
            while ((e = zin.getNextEntry()) != null) {
                if (e.isDirectory()) {
                    continue;
                }
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                int n;
                while ((n = zin.read(buf)) > 0) {
                    bos.write(buf, 0, n);
                }
                pkg.parts.put(e.getName(), bos.toByteArray());
            }
        }
        if (!pkg.parts.containsKey(Ooxml.PART_DOCUMENT)) {
            throw new IOException("Khong phai file .docx hop le: thieu " + Ooxml.PART_DOCUMENT);
        }
        return pkg;
    }

    public static DocxPackage read(byte[] bytes) throws IOException {
        return read(new ByteArrayInputStream(bytes));
    }

    public boolean has(String partName) {
        return parts.containsKey(partName);
    }

    public byte[] getRaw(String partName) {
        return parts.get(partName);
    }

    public void putRaw(String partName, byte[] data) {
        parts.put(partName, data);
        parsed.remove(partName);
        dirty.remove(partName);
    }

    public void removePart(String partName) {
        parts.remove(partName);
        parsed.remove(partName);
        dirty.remove(partName);
    }

    public Set<String> partNames() {
        return new java.util.LinkedHashSet<>(parts.keySet());
    }

    /** Parse (lazy, co cache) mot part XML. Tra ve null neu part khong ton tai. */
    public Document getXml(String partName) {
        if (!parts.containsKey(partName)) {
            return null;
        }
        return parsed.computeIfAbsent(partName, k -> {
            try {
                return newDocumentBuilder().parse(new InputSource(new ByteArrayInputStream(parts.get(k))));
            } catch (Exception ex) {
                throw new UncheckedIOException(new IOException("Khong parse duoc part " + k, ex));
            }
        });
    }

    /** Danh dau part da bi sua -> se duoc serialize lai khi {@link #write()}. */
    public void markDirty(String partName) {
        dirty.add(partName);
    }

    public void putXml(String partName, Document doc) {
        parsed.put(partName, doc);
        dirty.add(partName);
        parts.putIfAbsent(partName, new byte[0]);
    }

    public byte[] write() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zout = new ZipOutputStream(bos)) {
            for (Map.Entry<String, byte[]> en : parts.entrySet()) {
                String name = en.getKey();
                byte[] data = dirty.contains(name) ? serialize(parsed.get(name)) : en.getValue();
                ZipEntry ze = new ZipEntry(name);
                zout.putNextEntry(ze);
                zout.write(data);
                zout.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    public static DocumentBuilder newDocumentBuilder() throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setExpandEntityReferences(false);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        return f.newDocumentBuilder();
    }

    static byte[] serialize(Document doc) throws IOException {
        try {
            doc.setXmlStandalone(true);
            TransformerFactory tf = TransformerFactory.newInstance();
            tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            Transformer t = tf.newTransformer();
            // INDENT=no la bat buoc: them whitespace se lam hong noi dung w:t co xml:space="preserve".
            t.setOutputProperty(OutputKeys.INDENT, "no");
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
            t.setOutputProperty(OutputKeys.STANDALONE, "yes");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            t.transform(new DOMSource(doc), new StreamResult(out));
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IOException("Khong serialize duoc XML", ex);
        }
    }
}
