package com.campusdrive.portal.service;

import java.io.IOException;
import java.io.InputStream;

/**
 * Abstraction for resume file storage. Implementations decide where and how
 * resume files are persisted. The default implementation stores files on the
 * local filesystem outside of public web resources.
 */
public interface ResumeStorage {

    /**
     * Store a resume file and return the safe storage filename to persist in the DB.
     *
     * @param stream            the file content
     * @param originalFilename  the original client-provided filename (for reference only)
     * @param size              file size in bytes
     * @return the storage filename (safe, unique, no path traversal)
     * @throws IOException if the file cannot be stored
     */
    String store(InputStream stream, String originalFilename, long size) throws IOException;

    /**
     * Retrieve a stored resume file as an input stream.
     *
     * @param storageFilename the filename returned by {@link #store}
     * @return the file content stream
     * @throws IOException if the file cannot be read
     */
    InputStream retrieve(String storageFilename) throws IOException;

    /**
     * Delete a stored resume file. Silent on missing files.
     *
     * @param storageFilename the filename returned by {@link #store}
     * @throws IOException if deletion fails for reasons other than missing file
     */
    void delete(String storageFilename) throws IOException;
}
