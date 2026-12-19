/**
 * Transactional email (password reset, email verification). Reacts to the user module's events
 * after they commit; the event publication table makes delivery at-least-once. Nothing depends
 * on it.
 */
package com.wint.mail;
