export const getNoteHtmlContent = (content) => {
  if (!content) return "";

  if (typeof content !== "string") {
    return content.content || "";
  }

  try {
    const parsedContent = JSON.parse(content);
    return parsedContent?.content || "";
  } catch {
    return content;
  }
};
