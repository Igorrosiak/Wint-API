/**
 * A member's public GitHub activity on their profile: top repositories and languages, read from
 * the GitHub REST API for the account their profile links to, and cached in PostgreSQL. See ADR-0013.
 * Depends on {@code user}; nothing depends on it.
 */
package com.wint.github;
