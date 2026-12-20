package gt.edu.cunoc.electoral.partidos.core.readmodel;

// Contenido de un archivo para descargar, sin exponer su clave en S3
public record FileContent(byte[] bytes, String contentType) { }
