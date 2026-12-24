// Arranca Vitest usando la ruta del proyecto tal como figura en el disco.
//
// En Windows la terminal puede abrir la carpeta como k:\ o K:\. Node toma las dos como módulos
// distintos y Vitest falla con "Vitest failed to find the runner".
import { realpathSync } from 'node:fs'
import { pathToFileURL } from 'node:url'

process.chdir(realpathSync.native('.'))
await import(pathToFileURL(realpathSync.native('node_modules/vitest/vitest.mjs')).href)
