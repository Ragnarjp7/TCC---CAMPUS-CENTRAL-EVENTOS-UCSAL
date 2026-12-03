// Deixa o `node --test` rodar o TypeScript do app sem dependências novas:
// resolve o alias "@/" e imports sem extensão, e transpila .ts/.tsx com o typescript do projeto.
// Uso: node --import ./test/register.mjs --test "src/**/*.test.ts"
import fs from "node:fs";
import path from "node:path";
import { registerHooks } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const SRC = path.resolve(import.meta.dirname, "../src");
const CANDIDATES = ["", ".ts", ".tsx", "/index.ts", "/index.tsx"];

function findFile(base) {
  for (const suffix of CANDIDATES) {
    const file = base + suffix;
    if (fs.existsSync(file) && fs.statSync(file).isFile()) return file;
  }
  return null;
}

registerHooks({
  resolve(specifier, context, nextResolve) {
    const fromApp = specifier.startsWith("@/");
    const relative = specifier.startsWith("./") || specifier.startsWith("../");
    if (fromApp || (relative && context.parentURL?.startsWith("file:"))) {
      const base = fromApp
        ? path.join(SRC, specifier.slice(2))
        : path.resolve(path.dirname(fileURLToPath(context.parentURL)), specifier);
      const file = findFile(base);
      if (file) return { url: pathToFileURL(file).href, shortCircuit: true };
    }
    return nextResolve(specifier, context);
  },

  load(url, context, nextLoad) {
    if (!/\.tsx?$/.test(url)) return nextLoad(url, context);
    const source = fs.readFileSync(fileURLToPath(url), "utf8");
    const { outputText } = ts.transpileModule(source, {
      fileName: fileURLToPath(url),
      compilerOptions: {
        module: ts.ModuleKind.ESNext,
        target: ts.ScriptTarget.ES2022,
        jsx: ts.JsxEmit.ReactJSX,
        verbatimModuleSyntax: false,
      },
    });
    return { format: "module", source: outputText, shortCircuit: true };
  },
});
