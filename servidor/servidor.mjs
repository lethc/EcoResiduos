// Servidor de ejemplo para probar el envío de EcoResiduos. No necesita instalar nada: node servidor.mjs
// Guarda los registros en datos.json. No pide contraseña: es solo para pruebas en una red de confianza.
import { createServer } from 'node:http'
import { existsSync, readFileSync, renameSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const TIPOS = ['papel', 'plastico', 'metal', 'vidrio', 'organico', 'peligroso', 'no_aprovechable']
const UNIDADES = ['kg', 'g', 't', 'L', 'm³']
const texto = (v, max) => typeof v === 'string' && v.length <= max

/** Devuelve qué está mal en un registro, o null si está bien. */
function problema(r) {
  if (typeof r !== 'object' || r === null) return 'Se esperaba un objeto'
  if (!texto(r.codigo, 64) || !/^[\w-]+$/.test(r.codigo)) return 'Falta el código'
  if (!TIPOS.includes(r.tipo)) return 'Tipo de residuo desconocido'
  if (typeof r.cantidad !== 'number' || !(r.cantidad > 0)) return 'La cantidad debe ser mayor que cero'
  if (!UNIDADES.includes(r.unidad)) return 'Unidad desconocida'
  if (!texto(r.fecha, 10) || !/^\d{4}-\d\d-\d\d$/.test(r.fecha)) return 'La fecha debe ser AAAA-MM-DD'
  if (!texto(r.ubicacion, 80) || !r.ubicacion) return 'Falta el lugar'
  if (!texto(r.trabajador, 60) || !r.trabajador) return 'Falta quién registró'
  if (!texto(r.observaciones ?? '', 300)) return 'Las observaciones son demasiado largas'
  return null
}

const limpio = (v) => String(v).replace(/[&<>"]/g, (c) => `&#${c.charCodeAt(0)};`)

const pagina = (registros) => `<!doctype html><html lang="es"><meta charset="utf-8">
<meta name="viewport" content="width=device-width"><title>EcoResiduos: registros recibidos</title>
<style>body{font:16px/1.5 system-ui,sans-serif;margin:32px;color:#12231b}table{border-collapse:collapse}
th,td{text-align:left;padding:8px 16px 8px 0;border-bottom:1px solid #d2dbd5}td.n{text-align:right}</style>
<h1>Registros recibidos: ${registros.length}</h1><table><tr><th>Fecha<th>Residuo<th>Cantidad<th>Lugar<th>Registró<th>Observaciones</tr>
${registros.map((r) => `<tr><td>${limpio(r.fecha)}<td>${limpio(r.tipo)}<td class="n">${limpio(r.cantidad)} ${limpio(r.unidad)}<td>${limpio(r.ubicacion)}<td>${limpio(r.trabajador)}<td>${limpio(r.observaciones ?? '')}</tr>`).join('\n')}
</table></html>`

export function crearServidor(archivo) {
  const datos = archivo && existsSync(archivo) ? JSON.parse(readFileSync(archivo, 'utf8')) : { siguiente: 1, registros: [] }
  const guardar = () => {
    if (!archivo) return
    writeFileSync(`${archivo}.nuevo`, JSON.stringify(datos, null, 2))
    renameSync(`${archivo}.nuevo`, archivo)
  }

  return createServer(async (pedido, respuesta) => {
    const responder = (codigo, cuerpo) => {
      respuesta.writeHead(codigo, { 'content-type': 'application/json; charset=utf-8' })
      respuesta.end(cuerpo === undefined ? '' : JSON.stringify(cuerpo))
    }
    const ruta = new URL(pedido.url, 'http://servidor').pathname

    if (pedido.method === 'GET' && ruta === '/') {
      respuesta.writeHead(200, { 'content-type': 'text/html; charset=utf-8' })
      return respuesta.end(pagina(datos.registros))
    }
    if (pedido.method === 'GET' && ruta === '/residuos') return responder(200, datos.registros)

    if (pedido.method === 'POST' && ruta === '/residuos') {
      let cuerpo = ''
      pedido.setEncoding('utf8')
      for await (const parte of pedido) {
        cuerpo += parte
        if (cuerpo.length > 10_000) return responder(413, { error: 'Registro demasiado grande' })
      }
      let r
      try {
        r = JSON.parse(cuerpo)
      } catch {
        return responder(400, { error: 'El contenido no es JSON' })
      }
      const error = problema(r)
      if (error) return responder(400, { error })
      const { codigo, tipo, cantidad, unidad, fecha, ubicacion, observaciones = '', trabajador } = r
      // El celular puede enviar dos veces lo mismo si se corta la conexión: el código evita duplicados.
      const i = datos.registros.findIndex((otro) => otro.codigo === codigo)
      const id = i < 0 ? datos.siguiente++ : datos.registros[i].id
      const registro = { id, codigo, tipo, cantidad, unidad, fecha, ubicacion, observaciones, trabajador }
      if (i < 0) datos.registros.push(registro)
      else datos.registros[i] = registro
      guardar()
      return responder(i < 0 ? 201 : 200, registro)
    }

    const borrar = ruta.match(/^\/residuos\/([\w-]+)$/)
    if (pedido.method === 'DELETE' && borrar) {
      const i = datos.registros.findIndex((r) => r.codigo === borrar[1])
      if (i < 0) return responder(404, { error: 'No existe' })
      datos.registros.splice(i, 1)
      guardar()
      respuesta.writeHead(204)
      return respuesta.end()
    }
    responder(404, { error: 'No existe' })
  })
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const puerto = Number(process.env.PUERTO ?? 3000)
  // Por defecto solo responde a esta computadora. Con HOST=0.0.0.0 también a los celulares de la red.
  const host = process.env.HOST ?? '127.0.0.1'
  crearServidor(fileURLToPath(new URL('datos.json', import.meta.url))).listen(puerto, host, () => {
    console.log(`Servidor en http://${host}:${puerto}/`)
  })
}
