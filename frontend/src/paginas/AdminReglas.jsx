import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { SidebarAdmin } from '../componentes/comunes/SidebarAdmin';
import { HeaderAdmin } from '../componentes/comunes/HeaderAdmin';
import ConfirmModal from '../components/ConfirmModal';
import GravedadBadge from '../components/GravedadBadge';
import {
  obtenerReglasActivas,
  compilarReglas,
  probarReglas,
  guardarReglas,
  restaurarReglasPorDefecto,
} from '../api/reglasService';

// ---------------------------------------------------------------- ejemplos para la demostracion

const EJEMPLOS = [
  {
    id: 'optimizaciones',
    nombre: 'Ejemplo con optimizaciones',
    fuente: `# 60 + 5 se pliega a 65 y "Y VERDADERO" se elimina
SI edad >= 60 + 5 Y VERDADERO ENTONCES GRAVEDAD MODERADA

# Despues de optimizar, es la misma condicion que la regla 1: nunca se aplica
SI edad >= 65 ENTONCES GRAVEDAD URGENTE

# 3 > 5 siempre es FALSO: la regla es codigo inalcanzable
SI 3 > 5 ENTONCES GRAVEDAD URGENTE

# Asigna lo mismo que el SINO: da igual si se cumple
SI peso > 100 ENTONCES GRAVEDAD LEVE

SINO GRAVEDAD LEVE
`,
  },
  {
    id: 'lexico',
    nombre: 'Error léxico',
    fuente: `SI edad >= 6@5 ENTONCES GRAVEDAD MODERADA
SI peso > 80. ENTONCES GRAVEDAD LEVE
`,
  },
  {
    id: 'sintactico',
    nombre: 'Error sintáctico',
    fuente: `SI edad >= 65 GRAVEDAD MODERADA
SI peso > 100 ENTONCES GRAVEDAD
SI ENTONCES GRAVEDAD URGENTE
`,
  },
  {
    id: 'semantico',
    nombre: 'Error semántico',
    fuente: `SI presion >= 180 ENTONCES GRAVEDAD URGENTE
SI edad + 5 ENTONCES GRAVEDAD MODERADA
SI edad >= 65 Y 3 ENTONCES GRAVEDAD MODERADA
`,
  },
  {
    id: 'advertencias',
    nombre: 'Advertencias',
    fuente: `SI presion_sistolica > 1800 ENTONCES GRAVEDAD URGENTE
SI edad >= 65 ENTONCES GRAVEDAD MODERADA
SI edad >= 65 ENTONCES GRAVEDAD URGENTE
`,
  },
];

const FASES = [
  { id: 'LEXICO', nombre: 'Léxico' },
  { id: 'SINTACTICO', nombre: 'Sintáctico' },
  { id: 'SEMANTICO', nombre: 'Semántico' },
  { id: 'INTERMEDIO', nombre: 'Código intermedio' },
  { id: 'OPTIMIZACION', nombre: 'Optimización' },
];

const PESTANAS = [
  { id: 'tokens', nombre: 'Tokens' },
  { id: 'arbol', nombre: 'Árbol sintáctico' },
  { id: 'simbolos', nombre: 'Tabla de símbolos' },
  { id: 'acciones', nombre: 'Acciones semánticas' },
  { id: 'codigo', nombre: 'Código intermedio' },
  { id: 'optimizacion', nombre: 'Optimizaciones' },
];

const NOMBRE_FASE_ERROR = { LEXICO: 'Léxico', SINTACTICO: 'Sintáctico', SEMANTICO: 'Semántico' };

const VITALES_INICIALES = { edad: '70', presionSistolica: '150', presionDiastolica: '', peso: '' };

function formatearFecha(iso) {
  if (!iso) return '';
  return new Date(iso).toLocaleString('es-MX', { dateStyle: 'medium', timeStyle: 'short' });
}

function numeroONulo(valor) {
  if (valor === '' || valor === null || valor === undefined) return null;
  const n = Number(valor);
  return Number.isFinite(n) ? n : null;
}

// ---------------------------------------------------------------- pagina

export default function AdminReglas() {
  const [activas, setActivas] = useState(null);
  const [fuente, setFuente] = useState('');
  const [cargando, setCargando] = useState(true);
  const [errorCarga, setErrorCarga] = useState('');

  const [resultado, setResultado] = useState(null);
  const [compilando, setCompilando] = useState(false);
  const [pestana, setPestana] = useState('tokens');

  const [guardando, setGuardando] = useState(false);
  const [aviso, setAviso] = useState(null); // { tipo: 'ok' | 'error', texto }
  const [confirmarRestaurar, setConfirmarRestaurar] = useState(false);

  const [vitales, setVitales] = useState(VITALES_INICIALES);
  const [prueba, setPrueba] = useState(null);
  const [probando, setProbando] = useState(false);

  const editorRef = useRef(null);
  const solicitudRef = useRef(0);

  const cargar = useCallback(async () => {
    setCargando(true);
    setErrorCarga('');
    try {
      const data = await obtenerReglasActivas();
      setActivas(data);
      setFuente(data.fuente);
    } catch {
      setErrorCarga('No se pudieron cargar las reglas. Verifica que el backend esté corriendo.');
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => { cargar(); }, [cargar]);

  // Compila automaticamente mientras se escribe (con retardo para no saturar el backend)
  useEffect(() => {
    if (cargando) return undefined;
    if (!fuente.trim()) {
      setResultado(null);
      return undefined;
    }
    const id = ++solicitudRef.current;
    setCompilando(true);
    const temporizador = setTimeout(async () => {
      try {
        const data = await compilarReglas(fuente);
        if (id === solicitudRef.current) setResultado(data);
      } catch {
        if (id === solicitudRef.current) setResultado(null);
      } finally {
        if (id === solicitudRef.current) setCompilando(false);
      }
    }, 450);
    return () => clearTimeout(temporizador);
  }, [fuente, cargando]);

  const hayCambios = activas && fuente !== activas.fuente;
  const lineasConError = useMemo(
    () => new Set((resultado?.errores || []).map((e) => e.linea)),
    [resultado],
  );

  async function guardar() {
    setGuardando(true);
    setAviso(null);
    try {
      const data = await guardarReglas(fuente);
      setActivas(data);
      setAviso({ tipo: 'ok', texto: 'Reglas guardadas. A partir de ahora el cálculo sin IA usa estas reglas.' });
    } catch (err) {
      const detalle = err.response?.data?.detalle;
      const texto = Array.isArray(detalle)
        ? `No se guardó: ${detalle.length} error(es). Revisa la lista debajo del editor.`
        : err.response?.data?.mensaje || 'No se pudieron guardar las reglas.';
      setAviso({ tipo: 'error', texto });
    } finally {
      setGuardando(false);
    }
  }

  async function restaurar() {
    setGuardando(true);
    setAviso(null);
    try {
      const data = await restaurarReglasPorDefecto();
      setActivas(data);
      setFuente(data.fuente);
      setAviso({ tipo: 'ok', texto: 'Se restauraron las reglas por defecto.' });
    } catch {
      setAviso({ tipo: 'error', texto: 'No se pudieron restaurar las reglas.' });
    } finally {
      setGuardando(false);
      setConfirmarRestaurar(false);
    }
  }

  async function ejecutarPrueba(e) {
    e.preventDefault();
    setProbando(true);
    try {
      const data = await probarReglas(fuente, {
        edad: numeroONulo(vitales.edad),
        presionSistolica: numeroONulo(vitales.presionSistolica),
        presionDiastolica: numeroONulo(vitales.presionDiastolica),
        peso: numeroONulo(vitales.peso),
      });
      setPrueba(data);
    } catch {
      setPrueba({ errorRed: true });
    } finally {
      setProbando(false);
    }
  }

  function irALinea(linea, columna) {
    const area = editorRef.current;
    if (!area) return;
    const lineas = fuente.split('\n');
    let inicio = 0;
    for (let i = 0; i < linea - 1 && i < lineas.length; i++) inicio += lineas[i].length + 1;
    const fin = inicio + (lineas[linea - 1]?.length ?? 0);
    area.focus();
    area.setSelectionRange(inicio + Math.max(0, columna - 1), fin);
  }

  function cargarEjemplo(id) {
    if (!id) return;
    const ejemplo = EJEMPLOS.find((e) => e.id === id);
    if (ejemplo) {
      setFuente(ejemplo.fuente);
      setAviso(null);
      setPrueba(null);
    }
  }

  return (
    <div className="flex min-h-screen bg-canvas text-ink antialiased">
      <SidebarAdmin />

      <div className="flex-1 flex flex-col min-w-0">
        <HeaderAdmin
          titulo="Reglas de triage"
          accionPrimaria={
            <button
              type="button"
              onClick={guardar}
              disabled={!hayCambios || guardando || !resultado?.exitoso}
              title={!resultado?.exitoso ? 'Corrige los errores antes de guardar' : undefined}
              className="flex items-center gap-2 rounded-lg bg-brand-700 px-4 py-2 text-sm font-semibold text-white transition-colors duration-150 hover:bg-brand-800 active:bg-brand-900 focus:outline-none focus:ring-2 focus:ring-brand-600 focus:ring-offset-2 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {guardando ? 'Guardando...' : 'Guardar y activar'}
            </button>
          }
        />

        <main className="flex-1 p-8 overflow-y-auto space-y-6">
          {cargando ? (
            <p className="py-10 text-center text-sm text-muted">Cargando reglas...</p>
          ) : errorCarga ? (
            <p className="py-10 text-center text-sm text-urgente font-medium" role="alert">{errorCarga}</p>
          ) : (
            <>
              <p className="max-w-3xl text-sm text-muted leading-6">
                Cuando la IA no responde, la gravedad de cada cita se calcula con estas reglas. Se evalúan de arriba
                hacia abajo y gana la primera que se cumple. Cada cambio pasa por el analizador léxico, sintáctico y
                semántico, se traduce a código intermedio y se optimiza antes de poder guardarse.
              </p>

              {aviso && (
                <div
                  role={aviso.tipo === 'error' ? 'alert' : 'status'}
                  className={`rounded-lg border px-4 py-3 text-sm font-medium ${
                    aviso.tipo === 'ok' ? 'border-leve/30 bg-leve/10 text-leve' : 'border-urgente/30 bg-urgente/10 text-urgente'
                  }`}
                >
                  {aviso.texto}
                </div>
              )}

              <div className="grid grid-cols-12 gap-6 items-start">
                {/* Editor */}
                <section className="col-span-12 xl:col-span-7 rounded-xl border border-line bg-white min-w-0">
                  <div className="px-6 py-4 border-b border-line flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <h2 className="text-sm font-semibold">Editor de reglas</h2>
                      <p className="text-xs text-muted mt-0.5">
                        {activas.porDefecto
                          ? 'Activas: reglas por defecto (equivalentes al cálculo original)'
                          : `Activas: guardadas por ${activas.actualizadoPor} el ${formatearFecha(activas.actualizadoEn)}`}
                        {hayCambios && <span className="ml-2 font-semibold text-moderada">· Cambios sin guardar</span>}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <select
                        value=""
                        onChange={(e) => cargarEjemplo(e.target.value)}
                        aria-label="Cargar ejemplo"
                        className="rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none"
                      >
                        <option value="">Cargar ejemplo…</option>
                        {EJEMPLOS.map((e) => <option key={e.id} value={e.id}>{e.nombre}</option>)}
                      </select>
                      {hayCambios && (
                        <button type="button" onClick={() => setFuente(activas.fuente)} className="btn-secondary py-2">
                          Descartar
                        </button>
                      )}
                      <button type="button" onClick={() => setConfirmarRestaurar(true)} className="btn-secondary py-2">
                        Restaurar
                      </button>
                    </div>
                  </div>

                  <EditorConLineas
                    refArea={editorRef}
                    valor={fuente}
                    onCambio={setFuente}
                    lineasConError={lineasConError}
                  />

                  <BarraFases resultado={resultado} compilando={compilando} vacio={!fuente.trim()} />

                  <ListaMensajes
                    errores={resultado?.errores || []}
                    advertencias={resultado?.advertencias || []}
                    onIr={irALinea}
                  />
                </section>

                {/* Probador */}
                <section className="col-span-12 xl:col-span-5 rounded-xl border border-line bg-white min-w-0">
                  <div className="px-6 py-4 border-b border-line">
                    <h2 className="text-sm font-semibold">Probar con un paciente</h2>
                    <p className="text-xs text-muted mt-0.5">
                      Ejecuta las reglas del editor en la máquina virtual. Deja un campo vacío para simular un dato no registrado.
                    </p>
                  </div>
                  <form onSubmit={ejecutarPrueba} className="p-6 space-y-4">
                    <div className="grid grid-cols-2 gap-4">
                      <CampoVital id="edad" etiqueta="Edad (años)" valor={vitales.edad} onCambio={(v) => setVitales({ ...vitales, edad: v })} />
                      <CampoVital id="peso" etiqueta="Peso (kg)" valor={vitales.peso} onCambio={(v) => setVitales({ ...vitales, peso: v })} />
                      <CampoVital id="sistolica" etiqueta="Sistólica (mmHg)" valor={vitales.presionSistolica} onCambio={(v) => setVitales({ ...vitales, presionSistolica: v })} />
                      <CampoVital id="diastolica" etiqueta="Diastólica (mmHg)" valor={vitales.presionDiastolica} onCambio={(v) => setVitales({ ...vitales, presionDiastolica: v })} />
                    </div>
                    <button type="submit" disabled={probando || !fuente.trim()} className="btn-primary">
                      {probando ? 'Ejecutando...' : 'Ejecutar reglas'}
                    </button>
                  </form>
                  <ResultadoPrueba prueba={prueba} />
                </section>
              </div>

              {/* Fases */}
              <section className="rounded-xl border border-line bg-white min-w-0">
                <div className="px-6 pt-4 border-b border-line">
                  <h2 className="text-sm font-semibold">Fases del compilador</h2>
                  <nav className="mt-3 -mb-px flex flex-wrap gap-1" aria-label="Fases">
                    {PESTANAS.map((p) => (
                      <button
                        key={p.id}
                        type="button"
                        onClick={() => setPestana(p.id)}
                        className={`border-b-2 px-3 py-2 text-sm transition-colors duration-150 ${
                          pestana === p.id
                            ? 'border-brand-700 font-semibold text-brand-800'
                            : 'border-transparent font-medium text-muted hover:text-ink'
                        }`}
                      >
                        {p.nombre}
                      </button>
                    ))}
                  </nav>
                </div>
                <div className="p-6">
                  {!resultado ? (
                    <p className="text-sm text-muted">Escribe reglas en el editor para ver cada fase.</p>
                  ) : (
                    <ContenidoPestana pestana={pestana} resultado={resultado} />
                  )}
                </div>
              </section>
            </>
          )}
        </main>
      </div>

      <ConfirmModal
        open={confirmarRestaurar}
        title="Restaurar reglas por defecto"
        message="Se activarán las reglas originales (equivalentes al cálculo fijo) y se perderán los cambios del editor."
        onConfirm={restaurar}
        onCancel={() => setConfirmarRestaurar(false)}
        loading={guardando}
        variante="normal"
      />
    </div>
  );
}

// ---------------------------------------------------------------- editor

function EditorConLineas({ refArea, valor, onCambio, lineasConError }) {
  const canalRef = useRef(null);
  const total = Math.max(valor.split('\n').length, 1);

  return (
    <div className="flex border-b border-line font-mono text-[13px] leading-6 bg-subtle/40">
      <div
        ref={canalRef}
        aria-hidden="true"
        className="select-none overflow-hidden py-3 text-right text-muted/70 bg-subtle border-r border-line min-w-[3rem]"
        style={{ height: '22rem' }}
      >
        {Array.from({ length: total }, (_, i) => (
          <div key={i} className={`px-3 ${lineasConError.has(i + 1) ? 'bg-urgente/15 text-urgente font-semibold' : ''}`}>
            {i + 1}
          </div>
        ))}
      </div>
      <textarea
        ref={refArea}
        value={valor}
        onChange={(e) => onCambio(e.target.value)}
        onScroll={(e) => { if (canalRef.current) canalRef.current.scrollTop = e.target.scrollTop; }}
        spellCheck={false}
        wrap="off"
        aria-label="Reglas de triage"
        className="flex-1 resize-none bg-white py-3 px-4 text-ink outline-none focus:ring-2 focus:ring-inset focus:ring-brand-700/30 scrollbar-thin"
        style={{ height: '22rem' }}
      />
    </div>
  );
}

function BarraFases({ resultado, compilando, vacio }) {
  const indiceFallo = resultado && !resultado.exitoso ? FASES.findIndex((f) => f.id === resultado.faseAlcanzada) : -1;

  return (
    <div className="px-6 py-3 border-b border-line flex flex-wrap items-center gap-2">
      {FASES.map((fase, i) => {
        let estado = 'pendiente';
        if (resultado && !vacio) {
          if (resultado.exitoso || i < indiceFallo) estado = 'ok';
          else if (i === indiceFallo) estado = 'error';
        }
        const estilos = {
          ok: 'bg-leve/10 text-leve border-leve/20',
          error: 'bg-urgente/10 text-urgente border-urgente/30',
          pendiente: 'bg-subtle text-muted border-line',
        }[estado];
        const icono = { ok: '✓', error: '✕', pendiente: '·' }[estado];
        return (
          <span key={fase.id} className="flex items-center gap-2">
            <span className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-xs font-semibold ${estilos}`}>
              <span aria-hidden="true">{icono}</span>{fase.nombre}
            </span>
            {i < FASES.length - 1 && <span className="text-line" aria-hidden="true">→</span>}
          </span>
        );
      })}
      {compilando && <span className="ml-auto text-xs text-muted">Analizando…</span>}
    </div>
  );
}

function ListaMensajes({ errores, advertencias, onIr }) {
  if (errores.length === 0 && advertencias.length === 0) {
    return <p className="px-6 py-4 text-sm text-muted">Sin errores ni advertencias.</p>;
  }
  return (
    <ul className="divide-y divide-line">
      {errores.map((e, i) => (
        <Mensaje key={`e${i}`} mensaje={e} tipo="error" onIr={onIr} />
      ))}
      {advertencias.map((e, i) => (
        <Mensaje key={`a${i}`} mensaje={e} tipo="advertencia" onIr={onIr} />
      ))}
    </ul>
  );
}

function Mensaje({ mensaje, tipo, onIr }) {
  const esError = tipo === 'error';
  return (
    <li>
      <button
        type="button"
        onClick={() => onIr(mensaje.linea, mensaje.columna)}
        className="w-full text-left px-6 py-3 flex items-start gap-3 hover:bg-subtle transition-colors duration-150"
      >
        <span className={`badge shrink-0 ${esError ? 'badge-urgente' : 'badge-moderada'}`}>
          {esError ? `Error ${NOMBRE_FASE_ERROR[mensaje.fase]?.toLowerCase()}` : 'Advertencia'}
        </span>
        <span className="text-sm">
          <span className="font-mono text-xs text-muted mr-2">{mensaje.linea}:{mensaje.columna}</span>
          {mensaje.mensaje}
        </span>
      </button>
    </li>
  );
}

// ---------------------------------------------------------------- probador

function CampoVital({ id, etiqueta, valor, onCambio }) {
  return (
    <div>
      <label htmlFor={`vital-${id}`} className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
        {etiqueta}
      </label>
      <input
        id={`vital-${id}`}
        type="number"
        inputMode="decimal"
        value={valor}
        placeholder="sin dato"
        onChange={(e) => onCambio(e.target.value)}
        className="input-field py-2"
      />
    </div>
  );
}

function ResultadoPrueba({ prueba }) {
  if (!prueba) return null;
  if (prueba.errorRed) {
    return <p className="px-6 pb-6 text-sm text-urgente font-medium" role="alert">No se pudo ejecutar la prueba.</p>;
  }
  if (!prueba.ejecucion) {
    return (
      <p className="px-6 pb-6 text-sm text-urgente font-medium" role="alert">
        Las reglas tienen errores; corrígelos para poder ejecutarlas.
      </p>
    );
  }
  const { gravedad, regla, pasos, traza } = prueba.ejecucion;
  return (
    <div className="border-t border-line px-6 py-5 space-y-3">
      <div className="flex flex-wrap items-center gap-3">
        <GravedadBadge gravedad={gravedad} />
        <span className="text-sm">
          {regla === 0 ? 'Ninguna regla se cumplió: se aplicó el SINO' : `Se aplicó la regla ${regla}`}
        </span>
        <span className="text-xs text-muted ml-auto">{pasos} instrucciones ejecutadas</span>
      </div>
      <details className="group">
        <summary className="cursor-pointer text-xs font-semibold uppercase tracking-[0.06em] text-muted hover:text-ink">
          Traza de la máquina virtual
        </summary>
        <pre className="mt-2 max-h-72 overflow-auto rounded-lg bg-brand-900 p-4 text-[12px] leading-5 text-white/90 scrollbar-thin">
          {traza.join('\n')}
        </pre>
      </details>
    </div>
  );
}

// ---------------------------------------------------------------- pestanas de fases

function ContenidoPestana({ pestana, resultado }) {
  switch (pestana) {
    case 'tokens':
      return <VistaTokens tokens={resultado.tokens} />;
    case 'arbol':
      return resultado.arbol
        ? <div className="font-mono text-[13px] leading-6"><NodoArbol nodo={resultado.arbol} raiz /></div>
        : <NoDisponible resultado={resultado} />;
    case 'simbolos':
      return <VistaSimbolos entradas={resultado.tablaSimbolos} />;
    case 'acciones':
      return resultado.accionesSemanticas?.length
        ? <pre className="text-[12px] leading-5 font-mono text-ink whitespace-pre-wrap">{resultado.accionesSemanticas.join('\n')}</pre>
        : <NoDisponible resultado={resultado} />;
    case 'codigo':
      return resultado.exitoso
        ? <VistaCodigo original={resultado.codigoIntermedio} optimizado={resultado.codigoOptimizado} />
        : <NoDisponible resultado={resultado} />;
    case 'optimizacion':
      return resultado.exitoso
        ? <VistaOptimizaciones optimizaciones={resultado.optimizaciones} />
        : <NoDisponible resultado={resultado} />;
    default:
      return null;
  }
}

function NoDisponible({ resultado }) {
  const fase = NOMBRE_FASE_ERROR[resultado.faseAlcanzada]?.toLowerCase() || resultado.faseAlcanzada;
  return (
    <p className="text-sm text-muted">
      No disponible: la compilación se detuvo en el análisis {fase}. Corrige los errores marcados en el editor.
    </p>
  );
}

function VistaTokens({ tokens }) {
  const visibles = tokens.filter((t) => t.tipo !== 'SALTO_LINEA');
  return (
    <div>
      <p className="text-xs text-muted mb-3">
        {visibles.length} tokens (más {tokens.length - visibles.length} saltos de línea). Los comentarios con # se descartan.
      </p>
      <div className="flex flex-wrap gap-1.5">
        {visibles.map((t, i) => (
          <span
            key={i}
            title={`Línea ${t.linea}, columna ${t.columna}`}
            className="inline-flex items-baseline gap-1.5 rounded-md border border-line bg-subtle px-2 py-1 font-mono text-[12px]"
          >
            <span className="text-[10px] font-sans font-semibold uppercase tracking-[0.04em] text-brand-700">{t.tipo}</span>
            <span className="text-ink">{t.lexema}</span>
          </span>
        ))}
      </div>
    </div>
  );
}

function NodoArbol({ nodo, raiz = false }) {
  return (
    <div className={raiz ? '' : 'pl-5 border-l border-line ml-2'}>
      <div className="flex items-center gap-2">
        {!raiz && <span className="w-3 border-t border-line" aria-hidden="true" />}
        <span className={nodo.hijos.length ? 'font-semibold text-brand-800' : 'text-ink'}>{nodo.etiqueta}</span>
      </div>
      {nodo.hijos.map((h, i) => <NodoArbol key={i} nodo={h} />)}
    </div>
  );
}

function VistaSimbolos({ entradas }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead>
          <tr className="text-left text-xs font-semibold uppercase tracking-[0.06em] text-muted border-b border-line">
            <th className="py-2 pr-4">Nombre</th>
            <th className="py-2 pr-4">Tipo</th>
            <th className="py-2 pr-4">Rango válido</th>
            <th className="py-2 pr-4">Origen del dato</th>
            <th className="py-2 pr-4 text-right">Usos</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-line">
          {entradas.map((s) => (
            <tr key={s.nombre}>
              <td className="py-2 pr-4 font-mono">{s.nombre}</td>
              <td className="py-2 pr-4">{s.tipo}</td>
              <td className="py-2 pr-4">{s.minimo} – {s.maximo} {s.unidad}</td>
              <td className="py-2 pr-4 font-mono text-xs text-muted">{s.origen}</td>
              <td className={`py-2 pr-4 text-right font-semibold ${s.usos ? 'text-ink' : 'text-muted'}`}>{s.usos}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function ListaCodigo({ titulo, codigo }) {
  return (
    <div className="min-w-0">
      <h3 className="text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">
        {titulo} · {codigo.length} instrucciones
      </h3>
      <ol className="max-h-[28rem] overflow-auto rounded-lg border border-line bg-subtle/50 py-2 font-mono text-[12px] leading-5 scrollbar-thin">
        {codigo.map((ins, i) => (
          <li key={i} className="flex gap-3 px-3">
            <span className="w-8 shrink-0 text-right text-muted/70">{String(i).padStart(3, '0')}</span>
            <span className={ins.op === 'LABEL' ? 'font-semibold text-brand-700' : 'pl-4'}>
              {ins.op === 'LABEL' ? `${ins.argumento}:` : ins.argumento ? `${ins.op} ${ins.argumento}` : ins.op}
            </span>
          </li>
        ))}
      </ol>
    </div>
  );
}

function VistaCodigo({ original, optimizado }) {
  return (
    <div className="grid gap-6 md:grid-cols-2">
      <ListaCodigo titulo="Generado" codigo={original} />
      <ListaCodigo titulo="Optimizado (el que se ejecuta)" codigo={optimizado} />
    </div>
  );
}

function VistaOptimizaciones({ optimizaciones }) {
  if (!optimizaciones.length) {
    return (
      <p className="text-sm text-muted">
        No se aplicó ninguna optimización: el código ya está en su forma mínima. Prueba el ejemplo “Ejemplo con optimizaciones”.
      </p>
    );
  }
  return (
    <ul className="space-y-3">
      {optimizaciones.map((o, i) => (
        <li key={i} className="rounded-lg border border-line p-4">
          <div className="flex flex-wrap items-center gap-2">
            <span className="badge badge-info">{o.tecnica}</span>
            <span className="text-xs text-muted">{o.regla === 0 ? 'SINO' : `Regla ${o.regla}`}</span>
          </div>
          <div className="mt-2 font-mono text-[12px] leading-5">
            <span className="text-urgente line-through decoration-urgente/40">{o.antes}</span>
            <span className="mx-2 text-muted">→</span>
            <span className="text-leve">{o.despues || '(eliminado)'}</span>
          </div>
          <p className="mt-2 text-xs text-muted leading-5">{o.justificacion}</p>
        </li>
      ))}
    </ul>
  );
}
