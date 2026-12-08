import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { Alert, Button, Card, Flex, Skeleton, Typography } from 'antd';
import { CheckCircleOutlined, RightOutlined } from '@ant-design/icons';
import { IconBriefcase, IconBuildingCommunity, IconUserShield } from '@tabler/icons-react';
import { estadoTonos, palette, type EstadoTono } from '../../../app/theme';
import { PATHS } from '../../../routes/paths';
import { useInformeGeneral, type InformeGeneral } from '../../reportes/api/informeGeneral';

// Los mismos íconos de Tabler que el menú lateral (menuItems), en grande: cada sección se reconoce igual en los dos lugares
const FONDO_ICONO = estadoTonos.marca.background;

/**
 * Inicio del Administrador e informe general de la plataforma (US-22, RI-04).
 *
 * Arriba, lo que espera una acción del Administrador (solicitudes pendientes, barrios sin Operador). Abajo, cómo se
 * reparten los barrios y las Empresas y Monotributistas por estado, con una barra de proporción. Cada estado lleva a
 * su listado ya filtrado (?filtro=, ?estado=), donde se ve cada uno con su estado y paginado (RNF-08).
 * Los números salen de una sola consulta al backend (GET /api/reportes/informe-general).
 */
export function InicioPage() {
  const { data, isLoading, isError } = useInformeGeneral();

  return (
    <Flex vertical gap={24} style={{ width: '100%', maxWidth: 1040, margin: '0 auto', padding: '8px 0 16px' }}>
      <div>
        <Typography.Title level={2} style={{ margin: 0 }}>
          ¡Bienvenido, Administrador!
        </Typography.Title>
        <Typography.Text type="secondary" style={{ fontSize: 15 }}>
          {fechaDeHoy()} · Así está la plataforma hoy
        </Typography.Text>
      </div>

      {isError ? (
        <Alert type="error" showIcon message="No se pudo cargar el informe general. Intentá nuevamente más tarde." />
      ) : isLoading || !data ? (
        <Card style={{ borderColor: palette.borderSoft }}>
          <Skeleton active paragraph={{ rows: 6 }} />
        </Card>
      ) : (
        <>
          <Pendientes informe={data} />
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(min(100%, 320px), 1fr))',
              gap: 20,
            }}
          >
            <PanelBarrios barrios={data.barrios} />
            <PanelPerfiles perfiles={data.perfiles} />
          </div>
          <PanelOperadores operadores={data.operadores} sinOperador={data.barrios.sinOperador} />
        </>
      )}
    </Flex>
  );
}

// ---------------------------------------------------------------------------------------------------------------
// Lo que espera una acción

function Pendientes({ informe }: { informe: InformeGeneral }) {
  const { pendientes } = informe.perfiles;
  const { sinOperador } = informe.barrios;

  if (pendientes === 0 && sinOperador === 0) {
    return (
      <Flex
        align="center"
        gap={12}
        style={{
          padding: '14px 18px',
          borderRadius: 12,
          background: estadoTonos.exito.background,
          border: `1px solid ${estadoTonos.exito.borderColor}`,
          color: estadoTonos.exito.color,
        }}
      >
        <CheckCircleOutlined style={{ fontSize: 20 }} />
        <span>Todo al día: no hay solicitudes por aprobar ni barrios esperando un Operador.</span>
      </Flex>
    );
  }

  return (
    <Card
      title={<span style={{ fontSize: 15 }}>Para revisar</span>}
      style={{ borderColor: palette.borderSoft }}
      styles={{ header: { minHeight: 44 }, body: { padding: '4px 0' } }}
    >
      {pendientes > 0 && (
        <Aviso
          cantidad={pendientes}
          texto={pendientes === 1 ? 'solicitud pendiente de aprobación' : 'solicitudes pendientes de aprobación'}
          accion="Revisar"
          to={`${PATHS.empresas}?estado=PENDIENTE`}
        />
      )}
      {sinOperador > 0 && (
        <Aviso
          cantidad={sinOperador}
          texto={
            sinOperador === 1
              ? 'barrio sin Operador asignado (no opera hasta tener uno)'
              : 'barrios sin Operador asignado (no operan hasta tener uno)'
          }
          accion="Asignar"
          to={`${PATHS.barrios}?filtro=SIN_OPERADOR`}
        />
      )}
    </Card>
  );
}

/** Una fila de "Para revisar": la cantidad dentro de la frase ("3 solicitudes pendientes...") y la acción a la derecha. */
function Aviso({ cantidad, texto, accion, to }: { cantidad: number; texto: string; accion: string; to: string }) {
  return (
    <Flex align="center" gap={12} wrap style={{ padding: '10px 24px' }}>
      <span
        aria-hidden="true"
        style={{ width: 8, height: 8, borderRadius: '50%', flexShrink: 0, background: estadoTonos.aviso.color }}
      />
      <span style={{ flex: '1 1 220px', color: palette.text }}>
        <strong>{cantidad}</strong> {texto}
      </span>
      <Link to={to}>
        <Button size="small">
          {accion} <RightOutlined style={{ fontSize: 10 }} />
        </Button>
      </Link>
    </Flex>
  );
}

// ---------------------------------------------------------------------------------------------------------------
// Paneles del informe

interface Segmento {
  etiqueta: string;
  cantidad: number;
  tono: EstadoTono;
  to: string;
  /** Una parte de la fila anterior (ej. Sin Operador dentro de Inactivos): va con sangría y no suma a la barra. */
  incluido?: boolean;
}

function PanelBarrios({ barrios }: { barrios: InformeGeneral['barrios'] }) {
  return (
    <Panel
      icono={<IconBuildingCommunity size={28} stroke={1.6} />}
      titulo="Barrios"
      total={barrios.total}
      vacio="Todavía no hay barrios cargados."
      verTodos={PATHS.barrios}
      segmentos={[
        { etiqueta: 'Activos', cantidad: barrios.activos, tono: 'exito', to: `${PATHS.barrios}?filtro=ACTIVO` },
        { etiqueta: 'Inactivos', cantidad: barrios.inactivos, tono: 'neutro', to: `${PATHS.barrios}?filtro=INACTIVO` },
        {
          etiqueta: 'Sin Operador asignado',
          cantidad: barrios.sinOperador,
          tono: 'aviso',
          to: `${PATHS.barrios}?filtro=SIN_OPERADOR`,
          incluido: true,
        },
      ]}
    />
  );
}

function PanelPerfiles({ perfiles }: { perfiles: InformeGeneral['perfiles'] }) {
  const a = (estado: string) => `${PATHS.empresas}?estado=${estado}`;
  return (
    <Panel
      icono={<IconBriefcase size={28} stroke={1.6} />}
      titulo="Empresas y Monotributistas"
      total={perfiles.total}
      subtitulo={`${perfiles.empresas} ${perfiles.empresas === 1 ? 'Empresa' : 'Empresas'} · ${perfiles.monotributistas} ${
        perfiles.monotributistas === 1 ? 'Monotributista' : 'Monotributistas'
      }`}
      vacio="Todavía no hay solicitudes de Empresas ni de Monotributistas."
      verTodos={PATHS.empresas}
      segmentos={[
        { etiqueta: 'Pendientes de aprobación', cantidad: perfiles.pendientes, tono: 'aviso', to: a('PENDIENTE') },
        { etiqueta: 'Aprobadas/os', cantidad: perfiles.aprobados, tono: 'exito', to: a('APROBADO') },
        { etiqueta: 'Rechazadas/os', cantidad: perfiles.rechazados, tono: 'error', to: a('RECHAZADO') },
        { etiqueta: 'Suspendidas/os', cantidad: perfiles.suspendidos, tono: 'suspendido', to: a('SUSPENDIDO') },
      ]}
    />
  );
}

interface PanelProps {
  icono: ReactNode;
  titulo: string;
  total: number;
  subtitulo?: string;
  vacio: string;
  verTodos: string;
  segmentos: Segmento[];
}

function Panel({ icono, titulo, total, subtitulo, vacio, verTodos, segmentos }: PanelProps) {
  const porcentajes = calcularPorcentajes(segmentos, total);
  return (
    <Card style={{ borderColor: palette.borderSoft, height: '100%' }} styles={{ body: { padding: 24 } }}>
      <Flex align="center" gap={14}>
        <IconoCaja>{icono}</IconoCaja>
        <div style={{ flex: 1, minWidth: 0 }}>
          <Typography.Text strong style={{ fontSize: 16, display: 'block' }}>
            {titulo}
          </Typography.Text>
          {subtitulo && total > 0 && (
            <Typography.Text type="secondary" style={{ fontSize: 13 }}>
              {subtitulo}
            </Typography.Text>
          )}
        </div>
        <span style={{ fontSize: 36, fontWeight: 700, lineHeight: 1, color: palette.text }} aria-label={`${total} en total`}>
          {total}
        </span>
      </Flex>

      {total === 0 ? (
        <Typography.Paragraph type="secondary" style={{ margin: '24px 0 0' }}>
          {vacio}
        </Typography.Paragraph>
      ) : (
        <>
          <BarraProporcion total={total} segmentos={segmentos} />
          <div role="list" style={{ marginTop: 8 }}>
            {segmentos.map((s, i) => (
              <FilaEstado key={s.etiqueta} segmento={s} porcentaje={porcentajes[i]} />
            ))}
          </div>
        </>
      )}

      <Link to={verTodos} style={{ display: 'inline-block', marginTop: 12, fontSize: 13 }}>
        Ver el listado completo <RightOutlined style={{ fontSize: 10 }} />
      </Link>
    </Card>
  );
}

/**
 * Barra horizontal partida en un tramo por estado, del ancho proporcional a su cantidad. Es decorativa
 * (aria-hidden): los mismos números están escritos en las filas de abajo. Si una fila es parte de la anterior
 * (incluido), su tramo se resta de esa para no contarlo dos veces.
 */
function BarraProporcion({ total, segmentos }: { total: number; segmentos: Segmento[] }) {
  const tramos = segmentos.map((s, i) => {
    const siguiente = segmentos[i + 1];
    const cantidad = siguiente?.incluido ? s.cantidad - siguiente.cantidad : s.cantidad;
    return { ...s, cantidad };
  });
  return (
    <div
      aria-hidden="true"
      style={{
        display: 'flex',
        height: 12,
        borderRadius: 999,
        overflow: 'hidden',
        background: palette.borderSoft,
        marginTop: 22,
        gap: 2,
      }}
    >
      {tramos
        .filter((t) => t.cantidad > 0)
        .map((t) => (
          <div
            key={t.etiqueta}
            title={`${t.etiqueta}: ${t.cantidad}`}
            style={{ width: `${(t.cantidad / total) * 100}%`, background: estadoTonos[t.tono].color }}
          />
        ))}
    </div>
  );
}

/**
 * Porcentaje de cada fila sobre el total, en enteros. Redondear cada fila por separado puede hacer que las filas
 * principales sumen 101 o 99 (62,5 y 37,5 pasan a 63 y 38). Por eso se reparte por el resto mayor: cada fila
 * principal toma la parte entera y los puntos que faltan para el total van a las de mayor parte decimal. Las filas
 * incluidas en la anterior no se suman con las demás y se redondean solas.
 */
function calcularPorcentajes(segmentos: Segmento[], total: number): number[] {
  if (total === 0) return segmentos.map(() => 0);
  const exactos = segmentos.map((s) => (s.cantidad / total) * 100);
  const resultado = exactos.map((e, i) => (segmentos[i].incluido ? Math.round(e) : Math.floor(e)));
  const principales = segmentos.map((_, i) => i).filter((i) => !segmentos[i].incluido);
  // Cuánto deben sumar las filas principales (100 si entre todas cubren el total) y cuántos puntos faltan
  // después de quedarse con la parte entera
  const objetivo = Math.round(principales.reduce((suma, i) => suma + exactos[i], 0));
  let faltan = objetivo - principales.reduce((suma, i) => suma + resultado[i], 0);
  // De mayor a menor parte decimal: esas filas reciben primero los puntos que faltan
  const porResto = [...principales].sort(
    (a, b) => exactos[b] - Math.floor(exactos[b]) - (exactos[a] - Math.floor(exactos[a])),
  );
  for (const i of porResto) {
    if (faltan <= 0) break;
    resultado[i] += 1;
    faltan -= 1;
  }
  return resultado;
}

/** "10 Activos (63%)" o, si es parte de la fila anterior, "5 de ellos sin Operador asignado (31%)". El % es sobre el total. */
function FilaEstado({ segmento, porcentaje }: { segmento: Segmento; porcentaje: number }) {
  const { etiqueta, cantidad, tono, to, incluido } = segmento;
  const texto = incluido ? `de ellos ${etiqueta.charAt(0).toLowerCase()}${etiqueta.slice(1)}` : etiqueta;
  return (
    <Link
      to={to}
      role="listitem"
      aria-label={`${cantidad} ${texto}, ${porcentaje}% del total. Ver el listado filtrado`}
      className="inicio-fila-estado"
      style={{
        display: 'flex',
        alignItems: 'center',
        gap: 10,
        padding: '8px 8px',
        paddingLeft: incluido ? 30 : 8,
        borderRadius: 8,
        color: palette.text,
      }}
    >
      <span
        style={{
          width: 10,
          height: 10,
          borderRadius: 3,
          flexShrink: 0,
          background: estadoTonos[tono].color,
        }}
      />
      <span style={{ flex: 1, color: incluido ? palette.textSecondary : palette.text }}>
        <strong style={{ color: palette.text }}>{cantidad}</strong> {texto}{' '}
        <span style={{ color: palette.textPlaceholder }}>({porcentaje}%)</span>
      </span>
      <RightOutlined style={{ color: palette.textPlaceholder, fontSize: 10 }} />
    </Link>
  );
}

function PanelOperadores({
  operadores,
  sinOperador,
}: {
  operadores: InformeGeneral['operadores'];
  sinOperador: number;
}) {
  const asignados = operadores.total - operadores.disponibles;
  // Dato para decidir: si hay barrios esperando, ¿alcanzan los Operadores libres o hay que crear alguno?
  const faltan = Math.max(sinOperador - operadores.disponibles, 0);
  return (
    <Card style={{ borderColor: palette.borderSoft }} styles={{ body: { padding: '18px 24px' } }}>
      <Flex align="center" gap={14} wrap>
        <IconoCaja>
          <IconUserShield size={28} stroke={1.6} />
        </IconoCaja>
        <div style={{ flex: '1 1 220px' }}>
          <Typography.Text strong style={{ fontSize: 16, display: 'block' }}>
            Operadores
          </Typography.Text>
          <Typography.Text type="secondary" style={{ fontSize: 13 }}>
            {operadores.total === 0
              ? 'Todavía no hay Operadores creados.'
              : `${asignados} a cargo de un barrio · ${operadores.disponibles} ${
                  operadores.disponibles === 1 ? 'disponible' : 'disponibles'
                } para asignar`}
            {faltan > 0 &&
              ` · Faltan ${faltan} para cubrir los barrios sin Operador`}
          </Typography.Text>
        </div>
        <span style={{ fontSize: 28, fontWeight: 700, color: palette.text }} aria-label={`${operadores.total} en total`}>
          {operadores.total}
        </span>
        <Link to={operadores.disponibles > 0 ? `${PATHS.operadores}?estado=DISPONIBLE` : PATHS.operadores}>
          <Button>Ver Operadores</Button>
        </Link>
      </Flex>
    </Card>
  );
}

function IconoCaja({ children }: { children: ReactNode }) {
  return (
    <span
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        width: 52,
        height: 52,
        borderRadius: 14,
        flexShrink: 0,
        background: FONDO_ICONO,
        color: palette.primary,
      }}
    >
      {children}
    </span>
  );
}

/** Ej. "Sábado 5 de diciembre". */
function fechaDeHoy(): string {
  const texto = new Date().toLocaleDateString('es-AR', { weekday: 'long', day: 'numeric', month: 'long' });
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}
