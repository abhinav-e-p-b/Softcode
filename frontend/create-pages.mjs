// Run inside the frontend folder: node create-pages.mjs
import { mkdirSync, writeFileSync } from "node:fs";

const pages = [["Landing", "/"], ["Login", "/login"], ["Register", "/register"], ["Candidate Dashboard", "/dashboard"], ["Question Catalogue", "/questions"], ["Question Details", "/questions/:id"], ["Submission Workspace", "/questions/:id/workspace"], ["Results Overview", "/results/:id"], ["Rule Evaluation", "/results/:id/rules"], ["About", "/about"], ["Account On Hold", "/on-hold"], ["Submission Confirmation", "/submissions/:id"], ["Analysis Progress", "/submissions/:id/progress"], ["Architecture Analysis", "/results/:id/architecture"], ["Recommendations", "/results/:id/recommendations"], ["Submission History", "/history"], ["Code Changes", "/results/:id/changes"], ["Admin Dashboard", "/admin"], ["Question Management", "/admin/questions"], ["Question Editor", "/admin/questions/edit"], ["Requirement Extraction", "/admin/questions/extract"], ["Question Preview", "/admin/questions/preview"], ["Knowledge Base", "/admin/knowledge"], ["Knowledge Editor", "/admin/knowledge/edit"], ["Rule Management", "/admin/rules"], ["Rule Testing", "/admin/rules/edit"], ["User Management", "/admin/users"], ["Submission Management", "/admin/submissions"], ["Analytics", "/admin/analytics"], ["Learn", "/learn"], ["Practice", "/practice"], ["Project Analyzer", "/analyzer"], ["Profile", "/profile"], ["Settings", "/settings"], ["Notifications", "/notifications"], ["Not Found", "*"]];
const comp = (name) => name.replaceAll(" ", "") + "Page";

mkdirSync("src/pages", { recursive: true });
for (const [name] of pages) {
  writeFileSync(`src/pages/${comp(name)}.tsx`,
    `export default function ${comp(name)}() {\n  return <h1>${name}</h1>;\n}\n`);
}

const imports = pages.map(([n]) => `import ${comp(n)} from "./pages/${comp(n)}";`).join("\n");
const routes = pages.map(([n, r]) => `      <Route path="${r}" element={<${comp(n)} />} />`).join("\n");
const links = pages.filter(([, r]) => r !== "*")
  .map(([n, r]) => `        <Link to="${r.replace(":id", "1")}">${n}</Link>`).join("\n");

writeFileSync("src/App.tsx", `import { BrowserRouter, Link, Routes, Route } from "react-router";
${imports}

export default function App() {
  return (
    <BrowserRouter>
      <nav style={{ display: "flex", flexWrap: "wrap", gap: 12 }}>
${links}
      </nav>
      <Routes>
${routes}
      </Routes>
    </BrowserRouter>
  );
}
`);
console.log(`Created ${pages.length} pages`);