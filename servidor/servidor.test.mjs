import { test } from 'node:test'
import assert from 'node:assert/strict'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { crearServidor } from './servidor.mjs'

const registro = { codigo: 'a-1', tipo: 'papel', cantidad: 12.5, unidad: 'kg', fecha: '2026-09-14', ubicacion: 'Almacén 2', observaciones: '', trabajador: 'Rosa Pérez' }

async function con(prueba, archivo) {
  const servidor = crearServidor(archivo)
  await new Promise((listo) => servidor.listen(0, '127.0.0.1', listo))
  const base = `http://127.0.0.1:${servidor.address().port}`
  const enviar = (r) => fetch(`${base}/residuos`, { method: 'POST', body: JSON.stringify(r) })
  try {
    await prueba({ base, enviar, lista: async () => (await fetch(`${base}/residuos`)).json() })
  } finally {
    servidor.close()
    servidor.closeAllConnections()
  }
}

test('guarda, reemplaza por código y borra', () => con(async ({ base, enviar, lista }) => {
  assert.equal((await enviar(registro)).status, 201)
  const otra = await enviar({ ...registro, cantidad: 20 })
  assert.equal(otra.status, 200)
  assert.equal((await otra.json()).id, 1)
  assert.deepEqual((await lista()).map((r) => r.cantidad), [20])
  assert.equal((await fetch(`${base}/residuos/a-1`, { method: 'DELETE' })).status, 204)
  assert.equal((await fetch(`${base}/residuos/a-1`, { method: 'DELETE' })).status, 404)
  assert.deepEqual(await lista(), [])
}))

test('rechaza datos incorrectos', () => con(async ({ base, enviar, lista }) => {
  for (const mal of [{ tipo: 'otro' }, { cantidad: 0 }, { cantidad: '5' }, { unidad: 'lb' }, { fecha: '14/09/2026' }, { ubicacion: '' }, { codigo: '../x' }]) {
    assert.equal((await enviar({ ...registro, ...mal })).status, 400, JSON.stringify(mal))
  }
  assert.equal((await fetch(`${base}/residuos`, { method: 'POST', body: '{' })).status, 400)
  assert.deepEqual(await lista(), [])
}))

test('conserva los datos al reiniciar y muestra texto seguro en la página', async () => {
  const carpeta = mkdtempSync(join(tmpdir(), 'eco-'))
  const archivo = join(carpeta, 'datos.json')
  try {
    await con(({ enviar }) => enviar({ ...registro, ubicacion: '<script>x</script>' }), archivo)
    await con(async ({ base, lista }) => {
      assert.equal((await lista()).length, 1)
      const pagina = await (await fetch(base)).text()
      assert.ok(!pagina.includes('<script>x'))
    }, archivo)
  } finally {
    rmSync(carpeta, { recursive: true })
  }
})
