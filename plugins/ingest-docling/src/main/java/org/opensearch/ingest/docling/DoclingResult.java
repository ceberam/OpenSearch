/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * The OpenSearch Contributors require contributions made to
 * this file be licensed under the Apache-2.0 license or a
 * compatible open source license.
 */

package org.opensearch.ingest.docling;

/**
 * Result object containing parsed document content and metadata from Docling.
 */
public class DoclingResult {
    private final String content;
    private final String title;
    private final String author;
    private final String date;
    private final String keywords;
    private final String contentType;
    private final long contentLength;
    private final String language;

    public DoclingResult(
        String content,
        String title,
        String author,
        String date,
        String keywords,
        String contentType,
        long contentLength,
        String language
    ) {
        this.content = content;
        this.title = title;
        this.author = author;
        this.date = date;
        this.keywords = keywords;
        this.contentType = contentType;
        this.contentLength = contentLength;
        this.language = language;
    }

    public String getContent() {
        return content;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getDate() {
        return date;
    }

    public String getKeywords() {
        return keywords;
    }

    public String getContentType() {
        return contentType;
    }

    public long getContentLength() {
        return contentLength;
    }

    public String getLanguage() {
        return language;
    }
}
