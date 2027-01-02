# 9. Mapa de navegación

[← Índice](README.md)

Las pantallas de la aplicación y cómo se llega a cada una.

```mermaid
flowchart LR
    login["<b>Entrar</b><br/>/login"]

    subgraph todos["Dueño y empleados"]
        inicio["<b>Inicio</b><br/>/"]
        elegir["<b>Elegir socio</b><br/>/pagos/nuevo"]
        dia["<b>Día suelto</b><br/>/pagos/dia"]
        bebida["<b>Bebida</b><br/>/pagos/bebida"]
        socios["<b>Socios</b><br/>/socios"]
        nuevo["<b>Nuevo socio</b><br/>/socios/nuevo"]
        ficha["<b>Ficha</b><br/>/socios/:id"]
        editar["<b>Editar</b><br/>/socios/:id/editar"]
        foto["<b>Foto</b><br/>/socios/:id/foto"]
        pago["<b>Registrar pago</b><br/>/socios/:id/pago"]
        saldo["<b>Cobrar saldo</b><br/>/socios/:id/saldo"]
    end

    subgraph dueno["Solo el dueño"]
        reportes["<b>Reportes</b><br/>/reportes"]
        config["<b>Configuración</b><br/>/configuracion"]
    end

    login --> inicio
    inicio --> elegir & dia & bebida & socios & reportes & config
    elegir --> pago
    elegir -->|"no aparece"| nuevo
    socios --> ficha & nuevo
    nuevo --> foto
    foto -->|"en un alta"| pago
    ficha --> pago & saldo & editar & foto
    reportes --> ficha

    classDef entrada fill:#f97316,stroke:#9a3412,color:#171717
    classDef comun fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef admin fill:#ffedd5,stroke:#f97316,color:#171717
    class login entrada
    class inicio,elegir,dia,bebida,socios,nuevo,ficha,editar,foto,pago,saldo comun
    class reportes,config admin
    style todos fill:#f9731610,stroke:#f97316
    style dueno fill:#f9731610,stroke:#f97316,stroke-dasharray:4 4
```

**El alta es un solo recorrido:** datos del socio → permiso y foto → primer pago.

## Pantallas sin sesión

Se abren desde el teléfono de otra persona, con un QR que muestra la aplicación.

```mermaid
flowchart LR
    foto["<b>Foto del socio</b><br/>/socios/:id/foto"] -->|QR| permiso["<b>Aviso y respuesta</b><br/>/permiso"]
    empleados["<b>Empleados</b><br/>en /configuracion"] -->|QR| invitacion["<b>Aceptar invitación</b><br/>/empleado"]
    invitacion -->|"cuando lo aprueban"| login["<b>Entrar</b><br/>/login"]

    classDef entrada fill:#f97316,stroke:#9a3412,color:#171717
    classDef comun fill:#171717,stroke:#f97316,stroke-width:2px,color:#ffffff
    classDef externo fill:#e5e7eb,stroke:#6b7280,color:#171717
    class foto,empleados comun
    class permiso,invitacion externo
    class login entrada
```

Las rutas están en [`App.tsx`](../../frontend/src/App.tsx). `AdminRoute` lleva al inicio a quien no es el dueño, y la API rechaza igual sus solicitudes.
