import { Form, App as AntdApp } from 'antd';
import { rutaListado } from '../../../shared/hooks/useParametrosUrl';
import { useNavigate } from 'react-router';
import { marcarErroresDeGuardia, useCrearGuardia } from '../api/guardias';
import { GuardiaForm } from '../components/GuardiaForm';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { PATHS } from '../../../routes/paths';
import { PaginaFormulario } from '../../../shared/components/PaginaFormulario';
import { useEnvioUnico } from '../../../shared/hooks/useEnvioUnico';

// US-32: alta de Guardia (Operador). Queda habilitado y asociado al barrio del Operador, que sale del token.
export function GuardiaNuevoPage() {
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const [form] = Form.useForm();
  const crear = useCrearGuardia();
  const puedeEnviar = useEnvioUnico(crear.isPending);

  const volver = () => navigate(rutaListado(PATHS.guardias));

  return (
    <PaginaFormulario titulo="Nuevo Guardia">
      <GuardiaForm
        form={form}
        loading={crear.isPending}
        textoBoton="Crear Guardia"
        onCancel={volver}
        onFinish={({ nombre, apellido, email, password }) => {
          // Doble clic o Enter dos veces: el segundo envío se descarta (ver useEnvioUnico)
          if (!puedeEnviar()) return;
          crear.mutate(
            { nombre, apellido, email, password: password ?? '' },
            {
              onSuccess: () => {
                message.success('Guardia creado.');
                volver();
              },
              onError: (err) => {
                if (!marcarErroresDeGuardia(form, err)) {
                  message.error(getErrorMessage(err));
                }
              },
            },
          );
        }}
      />
    </PaginaFormulario>
  );
}
