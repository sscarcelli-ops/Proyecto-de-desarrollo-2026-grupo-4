import { Divider, Typography } from 'antd';
import { useMiBarrio } from '../api/barrios';

// Nombre del barrio del Operador arriba de cada una de sus pantallas (Empresas y Monotributistas, Guardias e
// Historial de accesos), siempre en el mismo lugar: el Operador tiene un solo barrio y así sabe en cuál está.
export function NombreBarrioOperador() {
  const { data: barrio } = useMiBarrio();
  return (
    <>
      <Typography.Title level={4} style={{ margin: 0 }}>
        {/* Espacio mientras carga, para que la página no salte cuando llega el nombre */}
        {barrio?.nombre ?? ' '}
      </Typography.Title>
      <Divider style={{ marginTop: 12, marginBottom: 20 }} />
    </>
  );
}
