import { createReadStream, existsSync, statSync } from 'node:fs';
import { createServer } from 'node:http';
import { extname, join, normalize, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(fileURLToPath(new URL('.', import.meta.url)));
const preview = process.argv.includes('--preview');
const webRoot = preview ? join(root, 'dist') : root;
const port = Number(process.env.PORT || (preview ? 4173 : 5173));
const contentTypes = {
  '.css': 'text/css; charset=utf-8', '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8', '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml', '.png': 'image/png', '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg', '.ico': 'image/x-icon'
};

if (!existsSync(webRoot)) {
  console.error(`Frontend directory not found: ${webRoot}`);
  process.exit(1);
}

createServer((request, response) => {
  let pathname;
  try {
    pathname = decodeURIComponent(new URL(request.url, 'http://localhost').pathname);
  } catch {
    response.writeHead(400).end('Bad request');
    return;
  }

  if (pathname === '/') pathname = '/index.html';
  const relativePath = normalize(pathname.replace(/^[/\\]+/, ''));
  const isPublicAsset = !preview && /^(css|js)([/\\]|$)/.test(relativePath);
  const baseDirectory = isPublicAsset ? join(root, 'public') : webRoot;
  const filePath = resolve(baseDirectory, relativePath);
  if (filePath !== baseDirectory && !filePath.startsWith(`${baseDirectory}${sep}`)) {
    response.writeHead(403).end('Forbidden');
    return;
  }
  if (!existsSync(filePath) || !statSync(filePath).isFile()) {
    response.writeHead(404).end('Not found');
    return;
  }

  response.writeHead(200, { 'Content-Type': contentTypes[extname(filePath)] || 'application/octet-stream' });
  createReadStream(filePath).pipe(response);
}).listen(port, '127.0.0.1', () => {
  console.log(`Frontend ${preview ? 'preview' : 'development server'}: http://127.0.0.1:${port}`);
});
