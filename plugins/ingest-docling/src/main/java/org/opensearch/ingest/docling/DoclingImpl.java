/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * The OpenSearch Contributors require contributions made to
 * this file be licensed under the Apache-2.0 license or a
 * compatible open source license.
 */

package org.opensearch.ingest.docling;

import ai.docling.serve.api.DoclingServeApi;
import ai.docling.serve.api.convert.request.ConvertDocumentRequest;
import ai.docling.serve.api.convert.request.source.BytesSource;
import ai.docling.serve.api.convert.response.ConvertDocumentResponse;
import org.opensearch.SpecialPermission;

import java.io.IOException;
import java.security.AccessController;
import java.security.PermissionCollection;
import java.security.Permissions;
import java.security.PrivilegedActionException;
import java.security.PrivilegedExceptionAction;
import java.security.ProtectionDomain;
import java.util.PropertyPermission;

/**
 * Wrapper for Docling integration with security restrictions.
 * 
 * This class handles the conversion of documents using Docling Serve API.
 * Documents are converted to DoclingDocument format and then exported to markdown.
 */
final class DoclingImpl {

    private static final String DEFAULT_DOCLING_SERVER_URL = "http://localhost:5000";

    /**
     * Parse a document using Docling and return the result.
     * 
     * @param content The document content as bytes
     * @param doclingServerUrl The URL of the Docling Serve instance (optional)
     * @param limit Maximum number of characters to extract
     * @return DoclingResult containing the parsed content and metadata
     * @throws IOException if parsing fails
     */
    @SuppressWarnings("removal")
    static DoclingResult parse(final byte[] content, final String doclingServerUrl, final int limit) throws IOException {
        // Check that it's not unprivileged code like a script
        SpecialPermission.check();

        try {
            return AccessController.doPrivileged(
                (PrivilegedExceptionAction<DoclingResult>) () -> parseInternal(content, doclingServerUrl, limit),
                RESTRICTED_CONTEXT
            );
        } catch (PrivilegedActionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof IOException ioe) {
                throw ioe;
            } else {
                throw new IOException("Error parsing document with Docling", cause);
            }
        }
    }

    /**
     * Internal parsing method that uses Docling API.
     */
    private static DoclingResult parseInternal(byte[] content, String doclingServerUrl, int limit) throws IOException {
        String serverUrl = doclingServerUrl != null ? doclingServerUrl : DEFAULT_DOCLING_SERVER_URL;

        try {
            // Create Docling Serve API client
            DoclingServeApi doclingServeApi = DoclingServeApi.builder()
                .baseUrl(serverUrl)
                .build();

            // Create conversion request with bytes source
            ConvertDocumentRequest request = ConvertDocumentRequest.builder()
                .source(BytesSource.builder()
                    .bytes(content)
                    .build())
                .build();

            // Convert the document
            ConvertDocumentResponse response = doclingServeApi.convertSource(request);

            // Extract markdown content
            String markdownContent = response.getDocument().getMarkdownContent();
            
            // Apply character limit if specified
            if (limit > 0 && markdownContent != null && markdownContent.length() > limit) {
                markdownContent = markdownContent.substring(0, limit);
            }

            // Extract metadata from the DoclingDocument
            String title = extractMetadata(response, "title");
            String author = extractMetadata(response, "author");
            String date = extractMetadata(response, "date");
            String keywords = extractMetadata(response, "keywords");
            String contentType = extractMetadata(response, "content_type");
            String language = extractMetadata(response, "language");
            
            long contentLength = markdownContent != null ? markdownContent.length() : 0;

            return new DoclingResult(
                markdownContent,
                title,
                author,
                date,
                keywords,
                contentType,
                contentLength,
                language
            );
        } catch (Exception e) {
            throw new IOException("Failed to parse document with Docling", e);
        }
    }

    /**
     * Extract metadata from the Docling response.
     * This is a placeholder - actual implementation depends on Docling API structure.
     */
    private static String extractMetadata(ConvertDocumentResponse response, String key) {
        // TODO: Implement actual metadata extraction based on Docling API
        // For now, return null as metadata extraction depends on the actual
        // structure of DoclingDocument which may vary
        return null;
    }

    // Apply additional containment for Docling, intersected with current permissions
    @SuppressWarnings("removal")
    private static final java.security.AccessControlContext RESTRICTED_CONTEXT = new java.security.AccessControlContext(
        new ProtectionDomain[] { new ProtectionDomain(null, getRestrictedPermissions()) }
    );

    /**
     * Compute minimal permissions for Docling processing.
     */
    static PermissionCollection getRestrictedPermissions() {
        Permissions perms = new Permissions();
        
        // Property access needed for Docling
        perms.add(new PropertyPermission("*", "read"));
        
        // Network permissions for connecting to Docling Serve
        perms.add(new java.net.SocketPermission("*", "connect,resolve"));
        
        // Runtime permissions
        perms.add(new RuntimePermission("getenv.DOCLING_SERVER_URL"));
        perms.add(new RuntimePermission("accessDeclaredMembers"));
        perms.add(new RuntimePermission("getClassLoader"));
        
        perms.setReadOnly();
        return perms;
    }
}

