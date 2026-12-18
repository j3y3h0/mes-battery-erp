import { spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, writeFileSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const frontendRoot = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const toolDir = resolve(frontendRoot, 'node_modules/.openapi-tool')
const bin = resolve(toolDir, 'node_modules/.bin/openapi-typescript')

if (!existsSync(bin)) {
  mkdirSync(toolDir, { recursive: true })
  writeFileSync(
    resolve(toolDir, 'package.json'),
    JSON.stringify({ private: true, dependencies: { 'openapi-typescript': '7.13.0', typescript: '5.9.3' } }),
  )
  const install = spawnSync('npm', ['install', '--silent'], { cwd: toolDir, stdio: 'inherit' })
  if (install.status !== 0) process.exit(install.status ?? 1)
}

const output = resolve(frontendRoot, 'src/api/schema.d.ts')
const spec = process.argv[2] ?? 'http://localhost:8080/v3/api-docs'
const result = spawnSync(bin, [spec, '-o', output], { stdio: 'inherit' })
process.exit(result.status ?? 1)
