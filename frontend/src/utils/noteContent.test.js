import { getNoteHtmlContent } from "./noteContent";

describe("getNoteHtmlContent", () => {
  describe("falsy and empty values", () => {
    it("returns empty string for null", () => {
      expect(getNoteHtmlContent(null)).toBe("");
    });

    it("returns empty string for undefined", () => {
      expect(getNoteHtmlContent(undefined)).toBe("");
    });

    it("returns empty string for empty string", () => {
      expect(getNoteHtmlContent("")).toBe("");
    });

    it("returns empty string for 0", () => {
      expect(getNoteHtmlContent(0)).toBe("");
    });

    it("returns empty string for false", () => {
      expect(getNoteHtmlContent(false)).toBe("");
    });
  });

  describe("object inputs", () => {
    it("returns content.content for objects with content property", () => {
      const input = { content: "<p>Hello World</p>" };
      expect(getNoteHtmlContent(input)).toBe("<p>Hello World</p>");
    });

    it("returns empty string for objects without content property", () => {
      const input = { title: "Note Title" };
      expect(getNoteHtmlContent(input)).toBe("");
    });

    it("returns empty string for empty object", () => {
      expect(getNoteHtmlContent({})).toBe("");
    });

    it("returns content.content when content is an empty string", () => {
      const input = { content: "" };
      expect(getNoteHtmlContent(input)).toBe("");
    });
  });

  describe("JSON string inputs", () => {
    it("parses JSON string and returns content property", () => {
      const input = JSON.stringify({ content: "<p>Parsed content</p>" });
      expect(getNoteHtmlContent(input)).toBe("<p>Parsed content</p>");
    });

    it("returns empty string for JSON string without content property", () => {
      const input = JSON.stringify({ title: "No content key" });
      expect(getNoteHtmlContent(input)).toBe("");
    });

    it("returns empty string for JSON string with null content", () => {
      const input = JSON.stringify({ content: null });
      expect(getNoteHtmlContent(input)).toBe("");
    });
  });

  describe("non-JSON string inputs", () => {
    it("returns the original string for non-JSON strings", () => {
      const input = "Just a plain text note";
      expect(getNoteHtmlContent(input)).toBe("Just a plain text note");
    });

    it("returns the original string for invalid JSON", () => {
      const input = "{broken json: }}}";
      expect(getNoteHtmlContent(input)).toBe("{broken json: }}}");
    });

    it("returns the original string for HTML content that is not JSON", () => {
      const input = "<p>Some HTML</p>";
      expect(getNoteHtmlContent(input)).toBe("<p>Some HTML</p>");
    });
  });
});
