import { htmlToText } from "html-to-text";
import { auditLogsTruncateTexts, truncateText } from "./truncateText";

jest.mock("html-to-text", () => ({
  htmlToText: jest.fn((text) => text),
}));

describe("auditLogsTruncateTexts", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    // Default mock: strip HTML-like tags to simulate real behavior
    htmlToText.mockImplementation((text) =>
      text.replace(/<[^>]*>/g, "")
    );
  });

  it("returns plain text unchanged when shorter than default length (25)", () => {
    const text = "Short text";
    const result = auditLogsTruncateTexts(text);
    expect(result).toBe("Short text");
  });

  it("returns plain text unchanged when exactly 25 characters", () => {
    const text = "a".repeat(25);
    const result = auditLogsTruncateTexts(text);
    expect(result).toBe("a".repeat(25));
  });

  it("truncates plain text with '.....' when longer than default length", () => {
    const text = "This is a very long text that exceeds the limit";
    const result = auditLogsTruncateTexts(text);
    expect(result).toBe("This is a very long text " + ".....");
    expect(result.length).toBe(30); // 25 + 5 dots
  });

  it("uses custom length parameter", () => {
    const text = "Hello World";
    const result = auditLogsTruncateTexts(text, 5);
    expect(result).toBe("Hello.....");
  });

  it("strips HTML tags before truncating", () => {
    const text = "<p>Hello</p>";
    const result = auditLogsTruncateTexts(text);
    expect(htmlToText).toHaveBeenCalledWith(text, { wordwrap: false });
    expect(result).toBe("Hello");
  });

  it("handles empty string", () => {
    const text = "";
    const result = auditLogsTruncateTexts(text);
    expect(result).toBe("");
  });

  it("handles HTML with nested tags", () => {
    const text = "<div><p><strong>Nested</strong> content</p></div>";
    const result = auditLogsTruncateTexts(text);
    expect(result).toBe("Nested content");
  });

  it("passes wordwrap: false option to htmlToText", () => {
    auditLogsTruncateTexts("test");
    expect(htmlToText).toHaveBeenCalledWith("test", { wordwrap: false });
  });

  it("truncates long HTML content after stripping tags", () => {
    const text =
      "<div><p>This is a very long text that exceeds the default limit</p></div>";
    const result = auditLogsTruncateTexts(text);
    expect(result).toBe(
      "This is a very long text " + "....."
    );
  });
});

describe("truncateText", () => {
  it("returns text unchanged when shorter than 300 chars", () => {
    const text = "Hello World";
    expect(truncateText(text)).toBe("Hello World");
  });

  it("returns text unchanged when exactly 299 chars", () => {
    const text = "a".repeat(299);
    expect(truncateText(text)).toBe(text);
  });

  it("truncates with '.....' when text is 300 chars", () => {
    const text = "a".repeat(300);
    const result = truncateText(text);
    expect(result).toBe("a".repeat(300) + ".....");
  });

  it("truncates with '.....' when text is longer than 300 chars", () => {
    const text = "a".repeat(500);
    const result = truncateText(text);
    expect(result).toBe("a".repeat(300) + ".....");
    expect(result.length).toBe(305);
  });

  it("works with exactly 300 chars", () => {
    const text = "b".repeat(300);
    const result = truncateText(text);
    expect(result).toBe("b".repeat(300) + ".....");
  });
});
