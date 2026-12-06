import { cp, mkdir, readdir, readFile, rm, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('.', import.meta.url));
const output = join(root, 'dist');
const apiUrl = (process.env.VITE_API_BASE_URL || '').replace(/\/$/, '');

await rm(output, { recursive: true, force: true });
await mkdir(output, { recursive: true });
await cp(join(root, 'public'), output, { recursive: true });

for (const name of await readdir(root)) {
  if (!name.endsWith('.html')) continue;
  const html = await readFile(join(root, name), 'utf8');
  await writeFile(join(output, name), html.replaceAll('%VITE_API_BASE_URL%', apiUrl));
}

console.log(`Frontend build written to ${output}`);
