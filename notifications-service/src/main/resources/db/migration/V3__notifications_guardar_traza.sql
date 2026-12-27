-- La entrega ocurre después, en una tarea: con la traza, el log del correo se une a la petición que lo originó.
ALTER TABLE notifications.notifications ADD COLUMN trace_id VARCHAR(64);
