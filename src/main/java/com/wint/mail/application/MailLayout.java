package com.wint.mail.application;

/** One call-to-action email, styled inline because most email clients ignore style sheets. */
final class MailLayout {

  private MailLayout() {
  }

  static String render(String greeting, String intro, String action, String link, String footnote,
    String signature) {
    return """
      <!DOCTYPE html>
      <html><body style="margin:0;padding:24px;background:#f4f4f5;font-family:Arial,sans-serif;color:#18181b">
      <div style="max-width:480px;margin:0 auto;background:#fff;border-radius:12px;padding:32px">
      <p style="font-size:20px;font-weight:bold;color:#6d28d9;margin:0 0 24px">Wint</p>
      <p>%s</p>
      <p>%s</p>
      <p style="margin:32px 0"><a href="%s" style="background:#6d28d9;color:#fff;padding:12px 20px;\
      border-radius:8px;text-decoration:none;font-weight:bold">%s</a></p>
      <p style="font-size:13px;color:#52525b">%s</p>
      <p style="font-size:13px;color:#52525b">%s</p>
      </div></body></html>
      """.formatted(escape(greeting), escape(intro), escape(link), escape(action), escape(footnote),
      escape(signature));
  }

  /** The user's name is theirs to choose: never let it become markup. */
  static String escape(String value) {
    StringBuilder out = new StringBuilder(value.length());
    for (char c : value.toCharArray()) {
      switch (c) {
        case '<' -> out.append("&lt;");
        case '>' -> out.append("&gt;");
        case '&' -> out.append("&amp;");
        case '"' -> out.append("&quot;");
        case '\'' -> out.append("&#39;");
        default -> out.append(c);
      }
    }
    return out.toString();
  }
}
