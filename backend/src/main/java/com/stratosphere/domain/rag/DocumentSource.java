package com.stratosphere.domain.rag;

/**
 * Where a document came from. Carried with every chunk so citations can
 * link back to the right system without coupling the retrieval layer
 * to any specific source.
 */
public enum DocumentSource {
    CONFLUENCE,
    GITHUB,
    SLACK,
    LOCAL,
    UNKNOWN
}
