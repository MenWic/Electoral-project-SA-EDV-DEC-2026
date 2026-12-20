package gt.edu.cunoc.electoral.partidos.core;

// Descarga sin exponer la clave de almacenamiento.
public record Download(byte[] bytes, String contentType) { }
