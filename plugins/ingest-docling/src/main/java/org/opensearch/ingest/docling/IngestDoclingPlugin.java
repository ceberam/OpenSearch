/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * The OpenSearch Contributors require contributions made to
 * this file be licensed under the Apache-2.0 license or a
 * compatible open source license.
 */

package org.opensearch.ingest.docling;

import org.opensearch.ingest.Processor;
import org.opensearch.plugins.IngestPlugin;
import org.opensearch.plugins.Plugin;

import java.util.Collections;
import java.util.Map;

/**
 * Plugin for ingest-docling.
 * 
 * This plugin provides document processing capabilities using Docling,
 * which can parse multiple document formats (PDF, DOCX, PPTX, XLSX, HTML, etc.)
 * and convert them to markdown or other formats.
 */
public class IngestDoclingPlugin extends Plugin implements IngestPlugin {

    @Override
    public Map<String, Processor.Factory> getProcessors(Processor.Parameters parameters) {
        return Collections.singletonMap(DoclingProcessor.TYPE, new DoclingProcessor.Factory());
    }
}
