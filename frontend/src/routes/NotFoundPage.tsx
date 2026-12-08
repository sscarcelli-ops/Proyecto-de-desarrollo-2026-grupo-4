import { Button, Result } from 'antd';
import { Link } from 'react-router';
import { PATHS } from './paths';

/**
 * Dirección que no existe en la app. "Volver al inicio" lleva al login, que con una sesión abierta redirige
 * a la pantalla del rol (guards.tsx).
 */
export function NotFoundPage() {
  return (
    <Result
      status="404"
      title="404"
      subTitle="La página que buscás no existe."
      extra={
        <Link to={PATHS.login}>
          <Button type="primary">Volver al inicio</Button>
        </Link>
      }
    />
  );
}
