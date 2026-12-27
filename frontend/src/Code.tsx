import Editor, { DiffEditor, loader } from "@monaco-editor/react";
import * as monaco from "monaco-editor/esm/vs/editor/editor.api";
import "monaco-editor/esm/vs/basic-languages/java/java.contribution";
import Worker from "monaco-editor/esm/vs/editor/editor.worker?worker";
self.MonacoEnvironment = { getWorker: () => new Worker() };
loader.config({ monaco });
export default function Code({
  original,
  modified,
}: {
  original: string;
  modified?: string;
}) {
  const opts = {
    readOnly: true,
    minimap: { enabled: false },
    automaticLayout: true,
    scrollBeyondLastLine: false,
    fontSize: 13,
    renderSideBySide: true,
    fontFamily: "JetBrains Mono,monospace",
  };
  const theme = document.querySelector(".light") ? "light" : "vs-dark";
  return modified ? (
    <DiffEditor
      original={original}
      modified={modified}
      theme={theme}
      options={opts}
      language="plaintext"
      height="390px"
    />
  ) : (
    <Editor
      value={original}
      theme={theme}
      language="java"
      height="420px"
      options={opts}
    />
  );
}
