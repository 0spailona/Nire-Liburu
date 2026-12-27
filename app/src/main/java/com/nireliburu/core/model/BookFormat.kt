package com.nireliburu.core.model

/**
 * Book file formats supported in v1 (library-domain Core Types, ADR-004:
 * txt + fb2 (+fb2.zip) + pdf; ADR-008 v1 scope).
 *
 * Persisted in Room as the enum name (`TXT`, `FB2`, `PDF`) via
 * `BookFormatConverter` — the wire/storage spelling mirrors the lowercase
 * names used inside the progress JSON (`txt` / `fb2` / `pdf`, ADR-002),
 * which the mapping in [ProgressRecord] handles.
 */
enum class BookFormat {
    TXT,
    FB2,
    PDF,
}
