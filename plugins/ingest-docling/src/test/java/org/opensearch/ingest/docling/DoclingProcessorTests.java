/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * The OpenSearch Contributors require contributions made to
 * this file be licensed under the Apache-2.0 license or a
 * compatible open source license.
 */

package org.opensearch.ingest.docling;

import org.opensearch.ingest.IngestDocument;
import org.opensearch.ingest.Processor;
import org.opensearch.ingest.RandomDocumentPicks;
import org.opensearch.test.OpenSearchTestCase;

import java.util.Base64;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

public class DoclingProcessorTests extends OpenSearchTestCase {

    public void testProcessorType() {
        DoclingProcessor processor = createProcessor("field", "target", EnumSet.allOf(DoclingProcessor.Property.class), 10000, false, null, null);
        assertThat(processor.getType(), is(DoclingProcessor.TYPE));
    }

    public void testProcessorConfiguration() {
        String field = "source_field";
        String targetField = "target_field";
        int indexedChars = 50000;
        String doclingServerUrl = "http://localhost:5000";
        
        DoclingProcessor processor = createProcessor(
            field,
            targetField,
            EnumSet.allOf(DoclingProcessor.Property.class),
            indexedChars,
            false,
            null,
            doclingServerUrl
        );
        
        assertThat(processor.getField(), is(field));
        assertThat(processor.getTargetField(), is(targetField));
        assertThat(processor.getIndexedChars(), is(indexedChars));
        assertThat(processor.getDoclingServerUrl(), is(doclingServerUrl));
    }

    public void testIgnoreMissing() throws Exception {
        DoclingProcessor processor = createProcessor("field", "target", EnumSet.allOf(DoclingProcessor.Property.class), 10000, true, null, null);
        IngestDocument ingestDocument = RandomDocumentPicks.randomIngestDocument(random());
        
        // Should not throw exception when field is missing and ignoreMissing is true
        IngestDocument result = processor.execute(ingestDocument);
        assertThat(result, notNullValue());
    }

    public void testNullFieldWithoutIgnoreMissing() {
        DoclingProcessor processor = createProcessor("field", "target", EnumSet.allOf(DoclingProcessor.Property.class), 10000, false, null, null);
        IngestDocument ingestDocument = RandomDocumentPicks.randomIngestDocument(random());
        
        // Should throw exception when field is missing and ignoreMissing is false
        Exception exception = expectThrows(IllegalArgumentException.class, () -> processor.execute(ingestDocument));
        assertThat(exception.getMessage(), containsString("field [field] is null"));
    }

    public void testFactory() throws Exception {
        Map<String, Object> config = new HashMap<>();
        config.put("field", "source_field");
        config.put("target_field", "target_field");
        config.put("indexed_chars", 50000);
        config.put("ignore_missing", true);
        config.put("docling_server_url", "http://localhost:5000");
        
        DoclingProcessor.Factory factory = new DoclingProcessor.Factory();
        DoclingProcessor processor = factory.create(null, "tag", "description", config);
        
        assertThat(processor, notNullValue());
        assertThat(processor.getField(), is("source_field"));
        assertThat(processor.getTargetField(), is("target_field"));
        assertThat(processor.getIndexedChars(), is(50000));
        assertThat(processor.isIgnoreMissing(), is(true));
        assertThat(processor.getDoclingServerUrl(), is("http://localhost:5000"));
    }

    public void testFactoryDefaults() throws Exception {
        Map<String, Object> config = new HashMap<>();
        config.put("field", "source_field");
        
        DoclingProcessor.Factory factory = new DoclingProcessor.Factory();
        DoclingProcessor processor = factory.create(null, "tag", "description", config);
        
        assertThat(processor, notNullValue());
        assertThat(processor.getField(), is("source_field"));
        assertThat(processor.getTargetField(), is("attachment")); // default
        assertThat(processor.getIndexedChars(), is(100000)); // default
        assertThat(processor.isIgnoreMissing(), is(false)); // default
    }

    private DoclingProcessor createProcessor(
        String field,
        String targetField,
        EnumSet<DoclingProcessor.Property> properties,
        int indexedChars,
        boolean ignoreMissing,
        String indexedCharsField,
        String doclingServerUrl
    ) {
        return new DoclingProcessor(
            randomAlphaOfLength(10),
            "description",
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

