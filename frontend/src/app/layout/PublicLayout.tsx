import { Flex, Typography } from 'antd';
import { CheckCircleOutlined } from '@ant-design/icons';
import { Outlet } from 'react-router';
import { Logo } from '../../shared/components/Logo';
import { palette } from '../theme';
import { usePantalla } from '../../shared/hooks/usePantalla';

/** Lo que muestra el panel de presentación: qué hace el sistema, en tres líneas */
const PUNTOS = [
  'Trabajadores con su documentación al día',
  'Ingresos y egresos registrados en la garita',
  'Cada barrio ve solo lo suyo',
];

/**
 * Layout de las pantallas sin sesión (wireframes de login, activación de cuenta, registro y
 * recuperar contraseña): fondo gris claro y el contenido en una tarjeta blanca.
 * En escritorio, la tarjeta suma a la izquierda un panel de presentación con el logo, el nombre y qué hace el
 * sistema; en tablet y celular queda solo el formulario, con el logo arriba a la izquierda.
 * El panel va solo en las pantallas de acceso (con `presentacion`): en el 404 o en la solicitud de perfil no aporta.
 */
export function PublicLayout({ presentacion = false }: { presentacion?: boolean }) {
  const { esCelular, esEscritorio: escritorio } = usePantalla();
  const esEscritorio = escritorio && presentacion;

  return (
    <Flex vertical style={{ minHeight: '100vh', background: palette.background, padding: '24px 16px' }}>
      {!esEscritorio && (
        <Flex align="center" gap={12} style={{ marginBottom: 24 }}>
          <Logo size={40} />
          <Typography.Text strong style={{ fontSize: 18 }}>Control de Accesos</Typography.Text>
        </Flex>
      )}
      {/* Centrada en la pantalla: el padding de abajo compensa el alto de la fila del logo */}
      <Flex justify="center" align="center" style={{ flex: 1, paddingBottom: esEscritorio ? 0 : 116 }}>
        <Flex
          style={{
            width: '100%',
            maxWidth: esEscritorio ? 1080 : 720,
            // T-07: sin esto, un contenido ancho estira la tarjeta más allá de la pantalla del celular
            minWidth: 0,
            background: palette.surface,
            border: `1px solid ${palette.borderSoft}`,
            borderRadius: 8,
            overflow: 'hidden',
          }}
        >
          {esEscritorio && <PanelPresentacion />}
          <div
            style={{
              flex: 1,
              minWidth: 0,
              // T-07: en el celular, menos margen interno para que el formulario tenga más lugar
              padding: esCelular ? '32px 16px' : '48px 24px',
              alignSelf: 'center',
            }}
          >
            <Outlet />
          </div>
        </Flex>
      </Flex>
    </Flex>
  );
}

/** Columna oscura, con los colores de la barra lateral: lo primero que se ve al abrir la app */
function PanelPresentacion() {
  return (
    <Flex
      vertical
      justify="center"
      gap={28}
      style={{ width: 360, flexShrink: 0, padding: '48px 40px', background: palette.sidebar }}
    >
      <Flex align="center" gap={12}>
        <Logo size={48} sobreOscuro />
        <Typography.Text strong style={{ fontSize: 20, color: palette.sidebarTextActive }}>
          Control de Accesos
        </Typography.Text>
      </Flex>
      <Typography.Paragraph style={{ fontSize: 16, lineHeight: 1.5, color: palette.sidebarText, margin: 0 }}>
        Quién entra a tu barrio privado, con qué documentación y a qué hora, en un solo lugar.
      </Typography.Paragraph>
      <Flex vertical gap={14}>
        {PUNTOS.map((punto) => (
          <Flex key={punto} align="center" gap={10}>
            <CheckCircleOutlined style={{ color: palette.sidebarTextActive, fontSize: 16 }} />
            <Typography.Text style={{ color: palette.sidebarText, fontSize: 14 }}>{punto}</Typography.Text>
          </Flex>
        ))}
      </Flex>
    </Flex>
  );
}
