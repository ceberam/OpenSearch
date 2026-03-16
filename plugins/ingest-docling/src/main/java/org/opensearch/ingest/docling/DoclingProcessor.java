/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * The OpenSearch Contributors require contributions made to
 * this file be licensed under the Apache-2.0 license or a
 * compatible open source license.
 */

package org.opensearch.ingest.docling;

import org.opensearch.OpenSearchParseException;
import org.opensearch.core.common.Strings;
import org.opensearch.ingest.AbstractProcessor;
import org.opensearch.ingest.IngestDocument;
import org.opensearch.ingest.Processor;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.opensearch.ingest.ConfigurationUtils.newConfigurationException;
import static org.opensearch.ingest.ConfigurationUtils.readBooleanProperty;
import static org.opensearch.ingest.ConfigurationUtils.readIntProperty;
import static org.opensearch.ingest.ConfigurationUtils.readOptionalList;
import static org.opensearch.ingest.ConfigurationUtils.readOptionalStringProperty;
import static org.opensearch.ingest.ConfigurationUtils.readStringProperty;

/**
 * Processor for extracting document content using Docling.
 * 
 * This processor takes a base64-encoded binary document and uses Docling
 * to extract text content and metadata. The document is converted to
 * DoclingDocument format and then exported to markdown.
 */
public final class DoclingProcessor extends AbstractProcessor {

    public static final String TYPE = "docling";

    private static final int NUMBER_OF_CHARS_INDEXED = 100000;

    private final String field;
    private final String targetField;
    private final Set<Property> properties;
    private final int indexedChars;
    private final boolean ignoreMissing;
    private final String indexedCharsField;
    private final String doclingServerUrl;

    DoclingProcessor(
        String tag,
        String description,
        String field,
        String targetField,
        Set<Property> properties,
        int indexedChars,
        boolean ignoreMissing,
        String indexedCharsField,
        String doclingServerUrl
    ) {
        super(tag, description);
        this.field = field;
        this.targetField = targetField;
        this.properties = properties;
        this.indexedChars = indexedChars;
        this.ignoreMissing = ignoreMissing;
        this.indexedCharsField = indexedCharsField;
        this.doclingServerUrl = doclingServerUrl;
    }

    boolean isIgnoreMissing() {
        return ignoreMissing;
    }

    @Override
    public IngestDocument execute(IngestDocument ingestDocument) {
        Map<String, Object> additionalFields = new HashMap<>();

        byte[] input = ingestDocument.getFieldValueAsBytes(field, ignoreMissing);

        if (input == null && ignoreMissing) {
            return ingestDocument;
        } else if (input == null) {
            throw new IllegalArgumentException("field [" + field + "] is null, cannot parse.");
        }

        Integer indexedChars = this.indexedChars;

        if (indexedCharsField != null) {
            // If the user provided the number of characters to be extracted as part of the document, we use it
            indexedChars = ingestDocument.getFieldValue(indexedCharsField, Integer.class, true);
            if (indexedChars == null) {
                // If the field does not exist we fall back to the global limit
                indexedChars = this.indexedChars;
            }
        }

        DoclingResult result;
        try {
            result = DoclingImpl.parse(input, doclingServerUrl, indexedChars);
        } catch (Exception e) {
            throw new OpenSearchParseException("Error parsing document in field [{}]", e, field);
        }

        if (properties.contains(Property.CONTENT) && Strings.hasLength(result.getContent())) {
            // Remove trailing newlines
            additionalFields.put(Property.CONTENT.toLowerCase(), result.getContent().trim());
        }

        if (properties.contains(Property.TITLE) && Strings.hasLength(result.getTitle())) {
            additionalFields.put(Property.TITLE.toLowerCase(), result.getTitle());
        }

        if (properties.contains(Property.AUTHOR) && Strings.hasLength(result.getAuthor())) {
            additionalFields.put(Property.AUTHOR.toLowerCase(), result.getAuthor());
        }

        if (properties.contains(Property.DATE) && Strings.hasLength(result.getDate())) {
            additionalFields.put(Property.DATE.toLowerCase(), result.getDate());
        }

        if (properties.contains(Property.KEYWORDS) && Strings.hasLength(result.getKeywords())) {
            additionalFields.put(Property.KEYWORDS.toLowerCase(), result.getKeywords());
        }

        if (properties.contains(Property.CONTENT_TYPE) && Strings.hasLength(result.getContentType())) {
            additionalFields.put(Property.CONTENT_TYPE.toLowerCase(), result.getContentType());
        }

        if (properties.contains(Property.CONTENT_LENGTH)) {
            long length = result.getContentLength() > 0 ? result.getContentLength() : result.getContent().length();
            additionalFields.put(Property.CONTENT_LENGTH.toLowerCase(), length);
        }

        if (properties.contains(Property.LANGUAGE) && Strings.hasLength(result.getLanguage())) {
            additionalFields.put(Property.LANGUAGE.toLowerCase(), result.getLanguage());
        }

        ingestDocument.setFieldValue(targetField, additionalFields);
        return ingestDocument;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    String getField() {
        return field;
    }

    String getTargetField() {
        return targetField;
    }

    Set<Property> getProperties() {
        return properties;
    }

    int getIndexedChars() {
        return indexedChars;
    }

    String getDoclingServerUrl() {
        return doclingServerUrl;
    }

    public static final class Factory implements Processor.Factory {

        static final Set<Property> DEFAULT_PROPERTIES = EnumSet.allOf(Property.class);

        @Override
        public DoclingProcessor create(
            Map<String, Processor.Factory> registry,
            String processorTag,
            String description,
            Map<String, Object> config
        ) throws Exception {
            String field = readStringProperty(TYPE, processorTag, config, "field");
            String targetField = readStringProperty(TYPE, processorTag, config, "target_field", "attachment");
            List<String> propertyNames = readOptionalList(TYPE, processorTag, config, "properties");
            int indexedChars = readIntProperty(TYPE, processorTag, config, "indexed_chars", NUMBER_OF_CHARS_INDEXED);
            boolean ignoreMissing = readBooleanProperty(TYPE, processorTag, config, "ignore_missing", false);
            String indexedCharsField = readOptionalStringProperty(TYPE, processorTag, config, "indexed_chars_field");
            String doclingServerUrl = readOptionalStringProperty(TYPE, processorTag, config, "docling_server_url");

            final Set<Property> properties;
            if (propertyNames != null) {
                properties = EnumSet.noneOf(Property.class);
                for (String fieldName : propertyNames) {
                    try {
                        properties.add(Property.parse(fieldName));
                    } catch (Exception e) {
                        throw newConfigurationException(
                            TYPE,
                            processorTag,
                            "properties",
                            "illegal field option [" + fieldName + "]. valid values are " + Arrays.toString(Property.values())
                        );
                    }
                }
            } else {
                properties = DEFAULT_PROPERTIES;
            }

            return new DoclingProcessor(
                processorTag,
                description,
                field,
                targetField,
                properties,
                indexedChars,
                ignoreMissing,
                indexedCharsField,
                doclingServerUrl
            );
        }
    }

    enum Property {

        CONTENT,
        TITLE,
        AUTHOR,
        KEYWORDS,
        DATE,
        CONTENT_TYPE,
        CONTENT_LENGTH,
        LANGUAGE;

        public static Property parse(String value) {
            return valueOf(value.toUpperCase(Locale.ROOT));
        }

        public String toLowerCase() {
            return this.toString().toLowerCase(Locale.ROOT);
        }
    }
}

