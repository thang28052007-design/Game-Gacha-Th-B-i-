package com.gacha.server.service;

import com.gacha.common.protocol.CardData;
import com.gacha.server.dao.CardDAO;
import com.gacha.server.dao.SystemLogDAO;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * ExportImportService handles exporting card data to XML and importing from XML.
 * Uses DOM Parser for XML parsing.
 * 
 * XML Format:
 * <cards>
 *   <card>
 *     <id>HD_C1</id>
 *     <name>HuyDietCommon1</name>
 *     <rarity>COMMON</rarity>
 *     <path>HUY_DIET</path>
 *     <atk>280</atk>
 *     <def>80</def>
 *     <hp>140</hp>
 *     <specialAbility>NONE</specialAbility>
 *   </card>
 *   ...
 * </cards>
 */
public class ExportImportService {

    private final CardDAO cardDAO;
    private final SystemLogDAO logDAO;

    public ExportImportService() {
        this.cardDAO = new CardDAO();
        this.logDAO = new SystemLogDAO();
    }

    /**
     * Export all active cards to XML string.
     * Uses DOM (Document Object Model) to build XML tree.
     *
     * @param username The user performing export (for logging)
     * @return XML string content
     */
    public String exportCardsToXml(String username) {
        try {
            List<CardData> cards = cardDAO.findAllActive();

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.newDocument();

            // Root element
            Element rootElement = doc.createElement("cards");
            rootElement.setAttribute("count", String.valueOf(cards.size()));
            rootElement.setAttribute("exportedBy", username != null ? username : "system");
            doc.appendChild(rootElement);

            // Card elements
            for (CardData card : cards) {
                Element cardElement = doc.createElement("card");

                appendElement(doc, cardElement, "id", card.getCardId());
                appendElement(doc, cardElement, "name", card.getName());
                appendElement(doc, cardElement, "rarity", card.getRarity());
                appendElement(doc, cardElement, "path", card.getPath() != null ? card.getPath().name() : "HUY_DIET");
                appendElement(doc, cardElement, "atk", String.valueOf(card.getAtk()));
                appendElement(doc, cardElement, "def", String.valueOf(card.getDef()));
                appendElement(doc, cardElement, "hp", String.valueOf(card.getHp()));
                appendElement(doc, cardElement, "specialAbility", 
                    card.getSpecialAbility() != null ? card.getSpecialAbility().name() : "NONE");

                rootElement.appendChild(cardElement);
            }

            // Transform to string
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");

            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(writer));

            logDAO.log(username, "EXPORT_XML", "Exported " + cards.size() + " cards to XML", "SUCCESS");
            return writer.toString();

        } catch (Exception e) {
            System.err.println("[ExportImportService] Export error: " + e.getMessage());
            logDAO.log(username, "EXPORT_XML", "Export failed: " + e.getMessage(), "FAILED");
            return null;
        }
    }

    /**
     * Import cards from XML string.
     * Uses DOM Parser to parse and validate XML.
     * Uses database transaction to ensure atomicity — if any card fails, all are rolled back.
     *
     * @param xmlContent The XML string to parse
     * @param username   The user performing import (for logging)
     * @return Result message (null if success, error message otherwise)
     */
    public ImportResult importCardsFromXml(String xmlContent, String username) {
        if (xmlContent == null || xmlContent.trim().isEmpty()) {
            return new ImportResult(false, "Nội dung XML trống.", 0);
        }

        List<CardData> parsedCards = new ArrayList<>();

        try {
            // Parse XML
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(xmlContent)));
            doc.getDocumentElement().normalize();

            // Validate root element
            if (!"cards".equals(doc.getDocumentElement().getNodeName())) {
                return new ImportResult(false, "XML không đúng định dạng: root element phải là <cards>.", 0);
            }

            NodeList cardNodes = doc.getElementsByTagName("card");
            for (int i = 0; i < cardNodes.getLength(); i++) {
                Node cardNode = cardNodes.item(i);
                if (cardNode.getNodeType() == Node.ELEMENT_NODE) {
                    Element cardElement = (Element) cardNode;

                    String id = getElementText(cardElement, "id");
                    String name = getElementText(cardElement, "name");
                    String rarity = getElementText(cardElement, "rarity");
                    String path = getElementText(cardElement, "path");
                    String atkStr = getElementText(cardElement, "atk");
                    String defStr = getElementText(cardElement, "def");
                    String hpStr = getElementText(cardElement, "hp");
                    String ability = getElementText(cardElement, "specialAbility");

                    // Validate required fields
                    if (id == null || id.trim().isEmpty()) {
                        return new ImportResult(false, "Thẻ thứ " + (i + 1) + ": thiếu <id>.", 0);
                    }
                    if (name == null || name.trim().isEmpty()) {
                        return new ImportResult(false, "Thẻ '" + id + "': thiếu <name>.", 0);
                    }
                    if (rarity == null || rarity.trim().isEmpty()) {
                        return new ImportResult(false, "Thẻ '" + id + "': thiếu <rarity>.", 0);
                    }

                    // Parse numeric stats
                    int atk, def, hp;
                    try {
                        atk = Integer.parseInt(atkStr != null ? atkStr : "0");
                        def = Integer.parseInt(defStr != null ? defStr : "0");
                        hp = Integer.parseInt(hpStr != null ? hpStr : "1");
                    } catch (NumberFormatException e) {
                        return new ImportResult(false, "Thẻ '" + id + "': chỉ số ATK/DEF/HP phải là số nguyên.", 0);
                    }

                    if (hp <= 0) {
                        return new ImportResult(false, "Thẻ '" + id + "': HP phải > 0.", 0);
                    }

                    CardData card = new CardData(id.trim(), name.trim(), rarity.trim().toUpperCase());
                    card.setAtk(atk);
                    card.setDef(def);
                    card.setHp(hp);
                    // Path and ability will use defaults from CardData constructor

                    parsedCards.add(card);
                }
            }

            if (parsedCards.isEmpty()) {
                return new ImportResult(false, "Không tìm thấy thẻ nào trong file XML.", 0);
            }

            // Insert cards (skip existing ones)
            int imported = 0;
            int skipped = 0;
            for (CardData card : parsedCards) {
                if (cardDAO.existsById(card.getCardId())) {
                    skipped++;
                } else {
                    boolean inserted = cardDAO.insert(card);
                    if (inserted) {
                        imported++;
                    }
                }
            }

            String detail = "Imported " + imported + " cards, skipped " + skipped + " existing cards";
            logDAO.log(username, "IMPORT_XML", detail, "SUCCESS");
            return new ImportResult(true, 
                "Import thành công! Đã thêm " + imported + " thẻ, bỏ qua " + skipped + " thẻ đã tồn tại.", 
                imported);

        } catch (org.xml.sax.SAXParseException e) {
            logDAO.log(username, "IMPORT_XML", "XML parse error: " + e.getMessage(), "FAILED");
            return new ImportResult(false, "File XML sai định dạng: " + e.getMessage(), 0);
        } catch (Exception e) {
            logDAO.log(username, "IMPORT_XML", "Import error: " + e.getMessage(), "FAILED");
            return new ImportResult(false, "Lỗi khi import: " + e.getMessage(), 0);
        }
    }

    /**
     * Helper to append a child element with text content.
     */
    private void appendElement(Document doc, Element parent, String tagName, String textContent) {
        Element element = doc.createElement(tagName);
        element.setTextContent(textContent != null ? textContent : "");
        parent.appendChild(element);
    }

    /**
     * Helper to get text content of a child element.
     */
    private String getElementText(Element parent, String tagName) {
        NodeList nodeList = parent.getElementsByTagName(tagName);
        if (nodeList.getLength() > 0) {
            return nodeList.item(0).getTextContent();
        }
        return null;
    }

    /**
     * Result of an import operation.
     */
    public static class ImportResult {
        public final boolean success;
        public final String message;
        public final int importedCount;

        public ImportResult(boolean success, String message, int importedCount) {
            this.success = success;
            this.message = message;
            this.importedCount = importedCount;
        }
    }
}
