// Syncs the changesets-managed version in package.json into gradle.properties
// (VERSION_NAME), which the vanniktech maven-publish plugin reads for every
// module's publication coordinates. Runs as part of `yarn changeset:version`.
import { readFile, writeFile } from 'node:fs/promises';

const packageJson = JSON.parse(await readFile('package.json', 'utf8'));
const version = packageJson.version;

const path = 'gradle.properties';
const properties = await readFile(path, 'utf8');
const updated = properties.replace(/^VERSION_NAME=.*$/m, `VERSION_NAME=${version}`);

if (updated === properties && !properties.includes(`VERSION_NAME=${version}`)) {
  throw new Error(`No VERSION_NAME entry found in ${path}`);
}

await writeFile(path, updated);
console.log(`Synced VERSION_NAME=${version} to ${path}`);
