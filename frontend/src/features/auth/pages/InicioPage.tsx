import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { Card, Flex, Skeleton, Typography } from 'antd';
import { RightOutlined } from '@ant-design/icons';
import { estadoTonos, palette, type EstadoTono } from '../../../app/theme';
import { PATHS } from '../../../routes/paths';
import { useBarrios } from '../../barrios/api/barrios';
import { useOperadores } from '../../operadores/api/operadores';
import { usePerfiles } from '../../perfiles/api/perfiles';
import { IconoBarrio, IconoEmpresa, IconoOperador } from '../components/IconosInicio';

const FONDO_ICONO = estadoTonos.marca.background;

/**
 * Inicio del Administrador (wireframe "¡Bienvenido, Administrador!"): bienvenida y un resumen de barrios,
 * Empresas y Monotributistas y Operadores, cada uno con un dato para actuar (activos, pendientes de aprobación,
 * disponibles para asignar). Cada tarjeta lleva a su listado. Los demás roles entran directo a su pantalla
 * (pantallaInicial).
 */
export function InicioPage() {
  // Solo interesan los totales: se pide una página de un elemento
  const barrios = useBarrios(1, 1);
  const barriosActivos = useBarrios(1, 1, 'ACTIVO');
  const perfiles = usePerfiles({ page: 1, size: 1 });
  const pendientes = usePerfiles({ page: 1, size: 1, estado: 'PENDIENTE' });
  const operadores = useOperadores({ page: 1, size: 1 });
  const disponibles = useOperadores({ page: 1, size: 1, estado: 'DISPONIBLE' });

  const activos = barriosActivos.data?.totalElements;
  const cantPendientes = pendientes.data?.totalElements;
  const cantDisponibles = disponibles.data?.totalElements;

  return (
    <Flex vertical align="center" style={{ padding: '32px 0 16px' }}>
      <Typography.Title level={2} style={{ margin: 0, textAlign: 'center' }}>
        ¡Bienvenido, Administrador!
      </Typography.Title>
      <Typography.Paragraph type="secondary" style={{ fontSize: 16, margin: '8px 0 0', textAlign: 'center' }}>
        Gestioná y controlá toda la información del sistema en un solo lugar
      </Typography.Paragraph>

      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
          gap: 20,
          width: '100%',
          maxWidth: 900,
          marginTop: 40,
        }}
      >
        <Resumen
          to={PATHS.barrios}
          icono={<IconoBarrio fondo={FONDO_ICONO} />}
          titulo="Barrios"
          cantidad={barrios.data?.totalElements}
          cargando={barrios.isLoading}
          detalle={activos === undefined ? undefined : `${activos} ${activos === 1 ? 'activo' : 'activos'}`}
          tono="exito"
        />
        <Resumen
          to={PATHS.empresas}
          icono={<IconoEmpresa fondo={FONDO_ICONO} />}
          titulo="Empresas y Monotributistas"
          cantidad={perfiles.data?.totalElements}
          cargando={perfiles.isLoading}
          detalle={
            cantPendientes === undefined
              ? undefined
              : cantPendientes === 0
                ? 'Sin solicitudes pendientes'
                : `${cantPendientes} ${cantPendientes === 1 ? 'pendiente' : 'pendientes'} de aprobación`
          }
          tono={cantPendientes ? 'aviso' : 'neutro'}
        />
        <Resumen
          to={PATHS.operadores}
          icono={<IconoOperador />}
          titulo="Operadores"
          cantidad={operadores.data?.totalElements}
          cargando={operadores.isLoading}
          detalle={
            cantDisponibles === undefined
              ? undefined
              : `${cantDisponibles} ${cantDisponibles === 1 ? 'disponible' : 'disponibles'} para asignar`
          }
          tono="marca"
        />
      </div>
    </Flex>
  );
}

interface ResumenProps {
  to: string;
  icono: ReactNode;
  titulo: string;
  cantidad?: number;
  cargando: boolean;
  detalle?: string;
  tono: EstadoTono;
}

function Resumen({ to, icono, titulo, cantidad, cargando, detalle, tono }: ResumenProps) {
  return (
    <Link to={to} aria-label={`${titulo}: ver listado`} style={{ display: 'block' }}>
      <Card hoverable style={{ height: '100%', borderColor: palette.borderSoft }} styles={{ body: { padding: 24, textAlign: 'center', position: 'relative' } }}>
        <Flex justify="center">
          <span
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
              width: 64,
              height: 64,
              borderRadius: 16,
              background: FONDO_ICONO,
              color: palette.text,
            }}
          >
            {icono}
          </span>
          <RightOutlined style={{ color: palette.textPlaceholder, fontSize: 12, position: 'absolute', top: 30, right: 24 }} />
        </Flex>

        {cargando ? (
          <Skeleton active title={false} paragraph={{ rows: 2 }} style={{ marginTop: 20 }} />
        ) : (
          <>
            <div style={{ fontSize: 40, fontWeight: 700, lineHeight: 1.1, color: palette.text, marginTop: 20 }}>
              {cantidad ?? '-'}
            </div>
            <Typography.Text strong style={{ fontSize: 15, display: 'block', marginTop: 4 }}>
              {titulo}
            </Typography.Text>
            {detalle && (
              <span
                style={{
                  display: 'inline-block',
                  marginTop: 12,
                  padding: '2px 10px',
                  borderRadius: 999,
                  fontSize: 12,
                  background: estadoTonos[tono].background,
                  color: estadoTonos[tono].color,
                  border: `1px solid ${estadoTonos[tono].borderColor}`,
                }}
              >
                {detalle}
              </span>
            )}
          </>
        )}
      </Card>
    </Link>
  );
}
